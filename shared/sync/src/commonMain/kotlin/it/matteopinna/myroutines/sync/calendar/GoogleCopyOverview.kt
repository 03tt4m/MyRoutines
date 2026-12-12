package it.matteopinna.myroutines.sync.calendar

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import app.cash.sqldelight.coroutines.mapToOne
import it.matteopinna.myroutines.core.coroutines.AppDispatchers
import it.matteopinna.myroutines.database.Google_copy_device
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import it.matteopinna.myroutines.database.SelectCopyRuleCategories
import it.matteopinna.myroutines.database.SelectCopyRuleProjects
import it.matteopinna.myroutines.database.SyncOutbox
import it.matteopinna.myroutines.database.calendar.recordGoogleCopyDevice
import kotlinx.coroutines.flow.Flow
import kotlin.time.Clock

/** What the "Copia su Google" settings read from the database: rule targets, devices and live copies. */
class GoogleCopyOverview(
    private val database: MyRoutinesDatabase,
    private val dispatchers: AppDispatchers,
    private val outbox: SyncOutbox,
    private val clock: Clock,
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

    fun excludeDevice(id: String, excluded: Boolean) {
        database.transaction {
            val row = database.googleCopyQueries.selectDevice(id).executeAsOneOrNull() ?: return@transaction
            if (row.deleted_at != null || (row.excluded == 1L) == excluded) return@transaction
            database.googleCopyQueries.setDeviceExcluded(
                if (excluded) 1L else 0L,
                clock.now().toEpochMilliseconds(),
                id,
            )
            outbox.recordGoogleCopyDevice(database.googleCopyQueries.selectDevice(id).executeAsOne())
        }
    }
}
