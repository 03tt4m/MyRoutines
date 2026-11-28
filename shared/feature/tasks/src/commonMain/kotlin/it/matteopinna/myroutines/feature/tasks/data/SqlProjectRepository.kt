package it.matteopinna.myroutines.feature.tasks.data

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import app.cash.sqldelight.coroutines.mapToOne
import app.cash.sqldelight.coroutines.mapToOneOrNull
import it.matteopinna.myroutines.core.coroutines.AppDispatchers
import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.core.id.IdGenerator
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import it.matteopinna.myroutines.database.SyncOperation
import it.matteopinna.myroutines.database.SyncOutbox
import it.matteopinna.myroutines.database.write
import it.matteopinna.myroutines.feature.tasks.domain.Priority
import it.matteopinna.myroutines.feature.tasks.domain.Progress
import it.matteopinna.myroutines.feature.tasks.domain.Project
import it.matteopinna.myroutines.feature.tasks.domain.ProjectRepository
import it.matteopinna.myroutines.feature.tasks.domain.ProjectState
import it.matteopinna.myroutines.feature.tasks.domain.ProjectTime
import it.matteopinna.myroutines.feature.tasks.domain.Task
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.datetime.LocalDate
import kotlin.time.Clock
import it.matteopinna.myroutines.database.Project as ProjectRow

internal class SqlProjectRepository(
    private val database: MyRoutinesDatabase,
    private val outbox: SyncOutbox,
    private val tasks: SqlTaskRepository,
    private val details: SqlProjectDetailsRepository,
    private val ids: IdGenerator,
    private val clock: Clock,
    private val dispatchers: AppDispatchers,
) : ProjectRepository {
    private val projects = database.projectQueries

    private val progress: Flow<Map<String, Progress>> =
        projects.countTasks().asFlow().mapToList(dispatchers.io).map { rows ->
            rows.associate {
                (it.project_id ?: "") to
                    Progress(
                        done = (it.done ?: 0L).toInt(),
                        total = it.total.toInt(),
                    )
            }
        }

    override fun observeAll(): Flow<List<Project>> =
        combine(projects.selectAll().asFlow().mapToList(dispatchers.io), progress) { rows, counts ->
            rows.map { it.toDomain(counts[it.id] ?: Progress.NONE) }
        }

    override fun observe(id: String): Flow<Project?> =
        combine(projects.selectById(id).asFlow().mapToOneOrNull(dispatchers.io), progress) { row, counts ->
            row?.takeIf { it.deleted_at == null }?.toDomain(counts[id] ?: Progress.NONE)
        }

    override fun observeTasks(projectId: String): Flow<List<Task>> = tasks.observeForProject(projectId)

    override fun observeTime(projectId: String, sinceMs: Long): Flow<ProjectTime> =
        projects.timeSpent(since = sinceMs, projectId = projectId).asFlow().mapToOne(dispatchers.io).map {
            ProjectTime(
                totalMinutes = (it.total_ms / MS_PER_MINUTE).toInt(),
                recentMinutes =
                    (
                        it.recent_ms /
                            MS_PER_MINUTE
                    ).toInt(),
            )
        }

    override suspend fun save(project: Project): Outcome<String> {
        project.validate()?.let { return Outcome.Failure(it) }
        return database.write(dispatchers) {
            val now = clock.now().toEpochMilliseconds()
            val existing = project.id.takeIf { it.isNotBlank() }?.let { projects.selectById(it).executeAsOneOrNull() }
            val id = existing?.id ?: ids.newId()
            if (existing == null) {
                projects.insert(
                    id = id,
                    name = project.name.trim(),
                    objective = project.objective,
                    notes = project.notes,
                    state = project.state.name,
                    priority = project.priority.level.toLong(),
                    start_date = project.startDate?.toString(),
                    due_date = project.dueDate?.toString(),
                    category_id = project.categoryId,
                    color = project.color.toLong(),
                    position = projects.maxPosition().executeAsOne() + 1,
                    created_at = now,
                    updated_at = now,
                )
            } else {
                projects.update(
                    name = project.name.trim(),
                    objective = project.objective,
                    notes = project.notes,
                    state = project.state.name,
                    priority = project.priority.level.toLong(),
                    startDate = project.startDate?.toString(),
                    dueDate = project.dueDate?.toString(),
                    categoryId = project.categoryId,
                    color = project.color.toLong(),
                    updatedAt = now,
                    id = id,
                )
            }
            record(id)
            id
        }
    }

    override suspend fun delete(id: String): Outcome<Unit> =
        database.write(dispatchers) {
            val now = clock.now().toEpochMilliseconds()
            val linked = database.taskQueries.selectIdsForProject(id).executeAsList()
            database.taskQueries.clearProject(updatedAt = now, projectId = id)
            linked.forEach(tasks::recordTask)
            details.removeAllOf(id, now)
            projects.setDeleted(deletedAt = now, updatedAt = now, id = id)
            record(id)
        }

    private fun record(id: String) {
        val row = projects.selectById(id).executeAsOne()
        val operation = if (row.deleted_at == null) SyncOperation.UPSERT else SyncOperation.DELETE
        outbox.record(SyncPayloads.PROJECT, id, row.version, operation, SyncPayloads.project(row), SyncPayloads.VERSION)
    }
}

private const val MS_PER_MINUTE = 60_000L

private fun ProjectRow.toDomain(progress: Progress) =
    Project(
        id = id,
        name = name,
        objective = objective,
        notes = notes,
        state = ProjectState.fromStorage(state),
        priority = Priority.fromLevel(priority),
        startDate = start_date?.let(LocalDate::parse),
        dueDate = due_date?.let(LocalDate::parse),
        categoryId = category_id,
        color = color.toInt(),
        progress = progress,
    )
