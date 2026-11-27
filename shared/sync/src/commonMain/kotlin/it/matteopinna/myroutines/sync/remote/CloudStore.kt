package it.matteopinna.myroutines.sync.remote

import it.matteopinna.myroutines.database.sync.RemoteChange
import it.matteopinna.myroutines.database.sync.SyncRow

/** Where the download stopped: server time of the last row read, and its document name to break ties. */
data class CloudCursor(
    val time: String,
    val name: String,
)

data class CloudPage(
    val changes: List<RemoteChange>,
    val next: CloudCursor?,
)

data class CloudDevice(
    val id: String,
    val name: String,
    val platform: String,
    val lastSyncAt: Long?,
)

/** The cloud side of the protocol (ADR 0007), independent of Firestore so the backend can change. */
interface CloudStore {
    suspend fun push(uid: String, token: String, deviceId: String, schema: Long, rows: List<SyncRow>)

    /** Rows changed after [after], oldest first. [CloudPage.next] is null when nothing was returned. */
    suspend fun pull(uid: String, token: String, after: CloudCursor?, limit: Int): CloudPage

    suspend fun registerDevice(uid: String, token: String, device: CloudDevice)

    suspend fun devices(uid: String, token: String): List<CloudDevice>

    /** Removes only the device's directory entry; this does not sign it out or revoke its session. */
    suspend fun removeDevice(uid: String, token: String, deviceId: String)
}
