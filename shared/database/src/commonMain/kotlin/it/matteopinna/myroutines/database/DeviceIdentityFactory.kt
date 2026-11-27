package it.matteopinna.myroutines.database

import app.cash.sqldelight.db.SqlDriver
import it.matteopinna.myroutines.core.coroutines.AppDispatchers
import it.matteopinna.myroutines.core.id.IdGenerator
import it.matteopinna.myroutines.database.sync.SyncRows
import kotlin.time.Clock

/** Builds the sync helpers outside Koin, for tests of other modules. */
object DeviceIdentityFactory {
    fun outbox(database: MyRoutinesDatabase, ids: IdGenerator, clock: Clock): SyncOutbox =
        SyncOutbox(database, DeviceIdentity(database, ids, clock), clock)

    fun syncRows(
        database: MyRoutinesDatabase,
        driver: SqlDriver,
        ids: IdGenerator,
        clock: Clock,
        dispatchers: AppDispatchers,
        sharedSettings: Set<String> = emptySet(),
    ): SyncRows {
        val identity = DeviceIdentity(database, ids, clock)
        return SyncRows(database, driver, identity, SyncOutbox(database, identity, clock), ids, clock, dispatchers) {
            sharedSettings
        }
    }
}
