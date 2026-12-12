package it.matteopinna.myroutines.sync.calendar

import it.matteopinna.myroutines.core.storage.KeyValueStore
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import it.matteopinna.myroutines.database.SyncOutbox
import it.matteopinna.myroutines.database.calendar.recordGoogleCopyDevice
import it.matteopinna.myroutines.sync.config.DeviceDescription
import kotlinx.coroutines.flow.first

private const val HOUR_MS = 60 * 60 * 1000L
private const val HEARTBEAT_MS = 6 * HOUR_MS

/** Which devices can copy to Google and which one is elected automatically. */
internal class CopyPresence(
    private val database: MyRoutinesDatabase,
    private val outbox: SyncOutbox,
    private val settings: KeyValueStore,
    private val device: DeviceDescription,
) {
    private val queries get() = database.googleCopyQueries

    /** This device's presence: written when it changes, or every few hours so the others know it is alive. */
    fun announce(ready: Boolean, now: Long) {
        val id = outbox.deviceId()
        val row = queries.selectDevice(id).executeAsOneOrNull()
        val fresh =
            row != null && row.deleted_at == null && (row.ready == 1L) == ready && row.name == device.name &&
                now - row.seen_at < HEARTBEAT_MS
        if (fresh) return
        database.transaction {
            queries.upsertDevice(id, device.name, device.platform, if (ready) 1L else 0L, now)
            recordDevice(id)
        }
    }

    /** Keeps this device eligible as a Google Tasks writer without changing its Calendar capability. */
    fun announceTasks(ready: Boolean, now: Long) {
        val id = outbox.deviceId()
        val row = queries.selectDevice(id).executeAsOneOrNull()
        val fresh =
            row != null && row.deleted_at == null && (row.tasks_ready == 1L) == ready && row.name == device.name &&
                now - row.seen_at < HEARTBEAT_MS
        if (fresh) return
        database.transaction {
            queries.upsertTaskDevice(id, device.name, device.platform, if (ready) 1L else 0L, now)
            recordDevice(id)
        }
    }

    fun isExcluded(deviceId: String = outbox.deviceId()): Boolean =
        queries.selectDevice(deviceId).executeAsOneOrNull()?.excluded == 1L

    suspend fun isCopier(now: Long): Boolean {
        val hours =
            settings.observe(CopySettings.TIMEOUT_HOURS).first()?.toIntOrNull()
                ?: CopySettings.DEFAULT_TIMEOUT_HOURS
        val devices =
            queries.selectDevices().executeAsList().map {
                CopyDevice(it.id, it.ready == 1L, it.seen_at, it.created_at, it.excluded == 1L)
            }
        return CopyElection.copier(devices, now, hours * HOUR_MS) == outbox.deviceId()
    }

    private fun recordDevice(id: String) = outbox.recordGoogleCopyDevice(queries.selectDevice(id).executeAsOne())
}
