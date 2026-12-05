package it.matteopinna.myroutines.sync.calendar

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import app.cash.sqldelight.coroutines.mapToOne
import it.matteopinna.myroutines.core.coroutines.AppDispatchers
import it.matteopinna.myroutines.database.Google_copy_device
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import it.matteopinna.myroutines.database.SelectCopyRuleCategories
import it.matteopinna.myroutines.database.SelectCopyRuleProjects
import kotlinx.coroutines.flow.Flow

/** What the "Copia su Google" settings read from the database: rule targets, devices and live copies. */
class GoogleCopyOverview(
    private val database: MyRoutinesDatabase,
    private val dispatchers: AppDispatchers,
) {
    fun categories(): Flow<List<SelectCopyRuleCategories>> =
        database.googleCopyQueries
            .selectCopyRuleCategories()
            .asFlow()
            .mapToList(dispatchers.io)

    fun projects(): Flow<List<SelectCopyRuleProjects>> =
        database.googleCopyQueries
            .selectCopyRuleProjects()
            .asFlow()
            .mapToList(dispatchers.io)

    fun devices(): Flow<List<Google_copy_device>> =
        database.googleCopyQueries
            .selectDevices()
            .asFlow()
            .mapToList(dispatchers.io)

    fun liveCopies(): Flow<Long> =
        database.googleCopyQueries
            .countLiveCopies()
            .asFlow()
            .mapToOne(dispatchers.io)
}
