package it.matteopinna.myroutines.database

import it.matteopinna.myroutines.core.id.IdGenerator
import kotlin.time.Clock

/** Returns this installation's ID, creating it on first launch. */
class DeviceIdentity internal constructor(
    private val database: MyRoutinesDatabase,
    private val idGenerator: IdGenerator,
    private val clock: Clock,
) {
    fun deviceId(): String =
        database.transactionWithResult {
            database.deviceInfoQueries.insertIfAbsent(idGenerator.newId(), clock.now().toEpochMilliseconds())
            database.deviceInfoQueries.selectDeviceId().executeAsOne()
        }
}
