package it.matteopinna.myroutines.feature.tasks.data

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import app.cash.sqldelight.coroutines.mapToOne
import it.matteopinna.myroutines.core.coroutines.AppDispatchers
import it.matteopinna.myroutines.core.error.AppError
import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.core.id.IdGenerator
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import it.matteopinna.myroutines.database.SyncOperation
import it.matteopinna.myroutines.database.SyncOutbox
import it.matteopinna.myroutines.database.write
import it.matteopinna.myroutines.feature.tasks.domain.DependencyGraph
import it.matteopinna.myroutines.feature.tasks.domain.DependencyKind
import it.matteopinna.myroutines.feature.tasks.domain.DependencyLink
import it.matteopinna.myroutines.feature.tasks.domain.DependencyNode
import it.matteopinna.myroutines.feature.tasks.domain.DependencyOperator
import it.matteopinna.myroutines.feature.tasks.domain.DependencyRepository
import it.matteopinna.myroutines.feature.tasks.domain.DependencyTreeRuleCodec
import it.matteopinna.myroutines.feature.tasks.domain.TaskDependencies
import it.matteopinna.myroutines.feature.tasks.domain.TaskState
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlin.time.Clock

internal class SqlDependencyRepository(
    private val database: MyRoutinesDatabase,
    private val outbox: SyncOutbox,
    private val ids: IdGenerator,
    private val clock: Clock,
    private val dispatchers: AppDispatchers,
) : DependencyRepository {
    private val queries = database.taskDependencyQueries

    override fun observe(taskId: String): Flow<TaskDependencies> =
        combine(
            queries
                .selectPrerequisites(taskId) { id, kind, operator, otherId, title, state ->
                    link(id, kind, operator, otherId, title, state)
                }.asFlow()
                .mapToList(dispatchers.io),
            queries
                .selectDependents(taskId) { id, kind, operator, otherId, title, state ->
                    link(id, kind, operator, otherId, title, state)
                }.asFlow()
                .mapToList(dispatchers.io),
        ) { prerequisites, dependents ->
            TaskDependencies(
                prerequisites = prerequisites,
                dependents = dependents,
                operator =
                    prerequisites.firstOrNull()?.operator ?: DependencyOperator.AND,
            )
        }

    override fun observeTree(taskId: String): Flow<DependencyNode?> =
        database.taskQueries
            .selectDependencyTree(taskId)
            .asFlow()
            .mapToOne(dispatchers.io)
            .map { DependencyTreeRuleCodec.decode(it) }

    override suspend fun saveTree(taskId: String, node: DependencyNode?) {
        database.write(dispatchers) {
            database.taskQueries.setDependencyTree(
                tree = DependencyTreeRuleCodec.encode(node),
                updatedAt = clock.now().toEpochMilliseconds(),
                id = taskId,
            )
        }
    }

    override suspend fun add(taskId: String, prerequisiteId: String, kind: DependencyKind): Outcome<Unit> =
        database
            .write(dispatchers) {
                if (queries.selectExisting(taskId, prerequisiteId).executeAsOneOrNull() != null) return@write
                val edges = queries.selectActiveEdges().executeAsList().map { it.task_id to it.depends_on_id }
                if (DependencyGraph.wouldCreateCycle(edges, taskId, prerequisiteId)) {
                    throw ValidationException(
                        AppError.Validation(FIELD_CYCLE, "Dependency cycle", AppError.Validation.Reason.CYCLE),
                    )
                }
                val id = ids.newId()
                val now = clock.now().toEpochMilliseconds()
                val operator = queries.selectOperator(taskId).executeAsOneOrNull() ?: DependencyOperator.AND.name
                queries.insert(id, taskId, prerequisiteId, kind.name, operator, now, now)
                record(id)
            }.unwrapValidation()

    override suspend fun setKind(dependencyId: String, kind: DependencyKind): Outcome<Unit> =
        database.write(dispatchers) {
            queries.setKind(kind = kind.name, updatedAt = clock.now().toEpochMilliseconds(), id = dependencyId)
            record(dependencyId)
        }

    override suspend fun setOperator(taskId: String, operator: DependencyOperator): Outcome<Unit> =
        database.write(dispatchers) {
            val now = clock.now().toEpochMilliseconds()
            queries.setOperator(operator = operator.name, updatedAt = now, taskId = taskId)
            queries.selectActiveForTask(taskId).executeAsList().forEach { record(it.id) }
        }

    override suspend fun remove(dependencyId: String): Outcome<Unit> =
        database.write(dispatchers) {
            val now = clock.now().toEpochMilliseconds()
            queries.setDeleted(deletedAt = now, updatedAt = now, id = dependencyId)
            record(dependencyId)
        }

    private fun record(id: String) {
        val row = queries.selectById(id).executeAsOne()
        val operation = if (row.deleted_at == null) SyncOperation.UPSERT else SyncOperation.DELETE
        outbox.record(
            SyncPayloads.TASK_DEPENDENCY,
            id,
            row.version,
            operation,
            SyncPayloads.dependency(row),
            SyncPayloads.VERSION,
        )
    }

    private fun link(id: String, kind: String, operator: String, otherId: String, title: String, state: String) =
        DependencyLink(
            id,
            DependencyKind.fromStorage(kind),
            otherId,
            title,
            TaskState.fromStorage(state),
            DependencyOperator.fromStorage(operator),
        )

    companion object {
        const val FIELD_CYCLE = "cycle"
    }
}
