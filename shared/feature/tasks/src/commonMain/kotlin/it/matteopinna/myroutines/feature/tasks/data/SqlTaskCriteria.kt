package it.matteopinna.myroutines.feature.tasks.data

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToOneOrNull
import it.matteopinna.myroutines.core.coroutines.AppDispatchers
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import it.matteopinna.myroutines.database.write
import it.matteopinna.myroutines.feature.tasks.domain.TaskCompletionRule
import it.matteopinna.myroutines.feature.tasks.domain.TaskCriteriaRepository
import it.matteopinna.myroutines.feature.tasks.domain.TaskCriterion
import it.matteopinna.myroutines.feature.tasks.domain.TaskState
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlin.time.Clock

internal class SqlTaskCriteria(
    private val database: MyRoutinesDatabase,
    private val writer: TaskWriter,
    private val clock: Clock,
    private val dispatchers: AppDispatchers,
) : TaskCriteriaRepository {
    private val tasks = database.taskQueries

    override fun observeCompletionRule(taskId: String): Flow<TaskCompletionRule> =
        tasks.selectById(taskId).asFlow().mapToOneOrNull(dispatchers.io).map { row ->
            TaskCompletionRule.fromStorage(row?.completion_rule.orEmpty())
        }

    override suspend fun setCompletionRule(taskId: String, rule: TaskCompletionRule) {
        database.write(dispatchers) {
            tasks.setCompletionRule(rule = rule.storage, updatedAt = clock.now().toEpochMilliseconds(), id = taskId)
            writer.record(taskId)
        }
    }

    override suspend fun unmetCriteria(taskId: String): Set<TaskCriterion> =
        withContext(dispatchers.io) {
            val row = tasks.selectById(taskId).executeAsOneOrNull() ?: return@withContext emptySet()
            val rule = TaskCompletionRule.fromStorage(row.completion_rule)
            if (rule.criteria.isEmpty()) return@withContext emptySet()
            rule.unmet(rule.criteria.filterTo(mutableSetOf()) { isMet(it, taskId, row.estimate_minutes) })
        }

    /** With nothing to tick, no subtasks or no estimate, there is nothing left to do. */
    private fun isMet(criterion: TaskCriterion, taskId: String, estimate: Long?): Boolean =
        when (criterion) {
            TaskCriterion.CHECKLIST -> {
                database.checklistItemQueries
                    .selectForTask(taskId)
                    .executeAsList()
                    .all { it.done != 0L }
            }

            TaskCriterion.SUBTASKS -> {
                tasks.selectChildren(taskId).executeAsList().none { TaskState.fromStorage(it.state).isOpen }
            }

            TaskCriterion.TIME -> {
                estimate == null || minutesOf(tasks.selectTrackedTimeOf(taskId).executeAsOne()) >= estimate
            }
        }
}
