package it.matteopinna.myroutines.feature.tasks.data

import it.matteopinna.myroutines.core.coroutines.AppDispatchers
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import it.matteopinna.myroutines.notifications.domain.OverdueSource
import kotlinx.coroutines.withContext
import kotlinx.datetime.LocalDate

/** Open top-level tasks past their deadline, oldest first, for the daily summary of late tasks. */
internal class TaskOverdueSource(
    private val database: MyRoutinesDatabase,
    private val dispatchers: AppDispatchers,
) : OverdueSource {
    override suspend fun overdueTitles(today: LocalDate): List<String> =
        withContext(dispatchers.io) {
            database.taskQueries
                .selectOverdue(today.toString())
                .executeAsList()
                .map { it.title }
        }
}
