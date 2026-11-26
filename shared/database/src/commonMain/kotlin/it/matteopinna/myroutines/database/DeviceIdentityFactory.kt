package it.matteopinna.myroutines.database

import it.matteopinna.myroutines.core.id.IdGenerator
import kotlin.time.Clock

/** Builds the sync helpers outside Koin, for tests of other modules. */
object DeviceIdentityFactory {
    fun outbox(database: MyRoutinesDatabase, ids: IdGenerator, clock: Clock): SyncOutbox =
        SyncOutbox(database, DeviceIdentity(database, ids, clock), clock)
}
