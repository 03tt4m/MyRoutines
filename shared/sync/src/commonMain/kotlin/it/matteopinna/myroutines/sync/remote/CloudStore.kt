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
    /** The Firebase sign-in this device runs on (`auth_time` of its token, in seconds); null if not yet known. */
    val session: Long? = null,
)

/** The cloud side of the protocol (ADR 0007), independent of Firestore so the backend can change. */
interface CloudStore {
    suspend fun push(uid: String, token: String, deviceId: String, schema: Long, rows: List<SyncRow>)

    /** Rows changed after [after], oldest first. [CloudPage.next] is null when nothing was returned. */
    suspend fun pull(uid: String, token: String, after: CloudCursor?, limit: Int): CloudPage

    /** Removes the documents of [rows] from the cloud for good. */
    suspend fun delete(uid: String, token: String, rows: List<SyncRow>)

    suspend fun registerDevice(uid: String, token: String, device: CloudDevice)

    suspend fun devices(uid: String, token: String): List<CloudDevice>

    /** Removes only the device's directory entry; this does not sign it out or revoke its session. */
    suspend fun removeDevice(uid: String, token: String, deviceId: String)

    /**
     * Refuses [session] from now on and drops [device] from the list in one step: the Firestore rules then deny
     * every request signed in with it (ADR 0026). [at] is the time of the revocation, for the record.
     */
    suspend fun revokeDevice(uid: String, token: String, device: CloudDevice, session: Long, at: Long)

    /** Claims the Google writer slot for one service with an expiry, across all connected devices. */
    suspend fun acquireGoogleWriter(
        uid: String,
        token: String,
        service: String,
        deviceId: String,
        now: Long,
        expiresAt: Long,
    ): Boolean = false

    /** Releases a slot only when it is still owned by [deviceId]. */
    suspend fun releaseGoogleWriter(uid: String, token: String, service: String, deviceId: String) = Unit
}
