package it.matteopinna.myroutines.database

import app.cash.sqldelight.db.SqlDriver
import it.matteopinna.myroutines.core.coroutines.AppDispatchers
import it.matteopinna.myroutines.core.id.IdGenerator
import it.matteopinna.myroutines.core.storage.SharedSettings
import it.matteopinna.myroutines.database.sync.SyncReconciler
import it.matteopinna.myroutines.database.sync.SyncRows
import it.matteopinna.myroutines.database.trash.Trash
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
        reconcilers: List<SyncReconciler> = emptyList(),
    ): SyncRows {
        val identity = DeviceIdentity(database, ids, clock)
        val outbox = SyncOutbox(database, identity, clock)
        return SyncRows(
            database,
            driver,
            identity,
            outbox,
            ids,
            clock,
            dispatchers,
            { SharedSettings(sharedSettings) },
            { reconcilers },
        )
    }

    fun trash(
        database: MyRoutinesDatabase,
        driver: SqlDriver,
        ids: IdGenerator,
        clock: Clock,
        dispatchers: AppDispatchers,
    ): Trash = Trash(database, driver, outbox(database, ids, clock), clock, dispatchers)
}
