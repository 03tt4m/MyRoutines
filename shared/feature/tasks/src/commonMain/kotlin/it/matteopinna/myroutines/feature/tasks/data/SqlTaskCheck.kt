package it.matteopinna.myroutines.feature.tasks.data

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import it.matteopinna.myroutines.core.coroutines.AppDispatchers
import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.core.task.TaskCheck
import it.matteopinna.myroutines.core.time.ZoneProvider
import it.matteopinna.myroutines.core.time.today
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import it.matteopinna.myroutines.feature.tasks.domain.ParentCompletion
import it.matteopinna.myroutines.feature.tasks.domain.TaskRepository
import it.matteopinna.myroutines.feature.tasks.domain.TaskState
import it.matteopinna.myroutines.feature.tasks.domain.needsBypass
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlin.time.Clock

/** The same rules as the task lists, without their dialogs: what would ask a question is left to the page. */
internal class SqlTaskCheck(
    private val repository: TaskRepository,
    private val parentCompletion: ParentCompletionSettings,
    private val database: MyRoutinesDatabase,
    private val dispatchers: AppDispatchers,
    private val clock: Clock,
    private val zones: ZoneProvider,
) : TaskCheck {
    override fun observeDone(): Flow<Set<String>> =
        database.taskQueries
            .selectCompletedIds()
            .asFlow()
            .mapToList(dispatchers.io)
            .map { it.toSet() }

    override suspend fun complete(taskId: String): Outcome<Boolean> {
        val task = repository.observeTask(taskId).first() ?: return Outcome.Success(false)
        // Done before its day: the task page asks when.
        val early = task.plannedDate?.let { it > clock.today(zones.current()) } == true
        val asks =
            early ||
                task.needsBypass() ||
                repository.unmetCriteria(taskId).isNotEmpty() ||
                (
                    parentCompletion.current(task.projectId, task.categoryId) != ParentCompletion.LEAVE &&
                        repository.observeSubtasks(taskId).first().any { it.state.isOpen }
                )
        if (asks) return Outcome.Success(false)
        return when (val outcome = repository.setState(taskId, TaskState.COMPLETED)) {
            is Outcome.Success -> Outcome.Success(true)
            is Outcome.Failure -> outcome
        }
    }

    override suspend fun reopen(taskId: String): Outcome<Unit> = repository.setState(taskId, TaskState.TODO)
}
