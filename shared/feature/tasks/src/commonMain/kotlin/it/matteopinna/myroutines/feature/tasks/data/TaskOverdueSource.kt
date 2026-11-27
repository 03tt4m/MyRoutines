package it.matteopinna.myroutines.feature.tasks.data

import it.matteopinna.myroutines.core.coroutines.AppDispatchers
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import it.matteopinna.myroutines.notifications.domain.OverdueSource
import it.matteopinna.myroutines.notifications.domain.OverdueTask
import kotlinx.coroutines.withContext
import kotlinx.datetime.LocalDate

/** Open top-level tasks past their deadline, oldest first, for the daily overdue notification. */
internal class TaskOverdueSource(
    private val database: MyRoutinesDatabase,
    private val dispatchers: AppDispatchers,
) : OverdueSource {
    override suspend fun overdueTasks(today: LocalDate): List<OverdueTask> =
        withContext(dispatchers.io) {
            database.taskQueries
                .selectOverdue(today.toString())
                .executeAsList()
                .mapNotNull { task ->
                    task.due_date?.let { dueDate -> OverdueTask(task.id, task.title, LocalDate.parse(dueDate)) }
                }
        }
}
