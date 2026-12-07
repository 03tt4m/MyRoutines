package it.matteopinna.myroutines.sync.engine

import it.matteopinna.myroutines.core.coroutines.AppDispatchers
import it.matteopinna.myroutines.database.sync.RemoteChange
import it.matteopinna.myroutines.database.sync.SyncProgress
import it.matteopinna.myroutines.database.sync.SyncRow
import it.matteopinna.myroutines.database.sync.SyncRows
import it.matteopinna.myroutines.sync.auth.SessionTokens
import it.matteopinna.myroutines.sync.auth.authTimeOf
import it.matteopinna.myroutines.sync.config.DeviceDescription
import it.matteopinna.myroutines.sync.remote.CloudCursor
import it.matteopinna.myroutines.sync.remote.CloudDevice
import it.matteopinna.myroutines.sync.remote.CloudException
import it.matteopinna.myroutines.sync.remote.CloudStore
import it.matteopinna.myroutines.sync.remote.DisabledRealtimeSyncSignal
import it.matteopinna.myroutines.sync.remote.RealtimeSyncSignal
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.withContext
import kotlin.time.Clock

data class SyncReport(
    val downloaded: Int = 0,
    val applied: Int = 0,
    val uploaded: Int = 0,
    val conflicts: Int = 0,
)

/**
 * One sync pass (ADR 0007): download everything changed since the cursor and merge it, then upload the
 * queue. Downloading first means a row edited elsewhere is merged before ours overwrites the cloud copy.
 */
class SyncEngine(
    private val rows: SyncRows,
    private val auth: SessionTokens,
    private val cloud: CloudStore,
    private val device: DeviceDescription,
    private val dispatchers: AppDispatchers,
    private val clock: Clock,
    private val signal: RealtimeSyncSignal = DisabledRealtimeSyncSignal,
) {
    private var lastDeviceUpdate: Long? = null

    suspend fun run(): SyncReport {
        val account = auth.account.value ?: throw CloudException.SignedOut("No account")
        val token = auth.idToken()
        val state = io { rows.state() }
        val upgraded = state != null && state.accountId == account.uid && state.schemaVersion != rows.schemaVersion
        val full = state == null || state.accountId != account.uid || upgraded || io { rows.fullResyncRequested() }

        // Before the download, so a column this update added is in its row before anything is merged or sent.
        io { rows.extraColumns.adopt() }
        val download = download(account.uid, token, if (full) null else state)
        io { stopIfReset(download, joined = state != null && state.accountId == account.uid) }
        val seen = if (full) mutableMapOf<String, SyncRow>() else null
        val report = io { rows.apply(download.changes, seen, upgraded) }
        // Progress is saved only after a successful merge: an interrupted first sync starts over next time.
        io {
            if (full) rows.startOver(account.uid)
            download.cursor?.let { rows.saveCursor(it.time, it.name) }
            if (full) {
                rows.enqueueAll(seen.orEmpty())
                rows.clearFullResync()
            }
        }

        val uploaded = upload(account.uid, token)
        io { rows.markSuccess() }
        registerDevice(account.uid, token)
        return SyncReport(download.changes.size, report.applied, uploaded, report.conflicts)
    }

    /**
     * Deletes every synced row and the device list of this account. The marker goes first, so that a deletion
     * cut short already stops the other devices. Revoked sessions stay revoked.
     */
    suspend fun deleteCloudData() {
        val account = auth.account.value ?: throw CloudException.SignedOut("No account")
        val token = auth.idToken()
        val now = clock.now().toEpochMilliseconds()
        cloud.push(account.uid, token, rows.deviceId(), rows.schemaVersion, listOf(CloudResetMarker.at(now)))
        io { rows.resetNotice.mark(now) }
        deleteRows(account.uid, token)
        cloud.devices(account.uid, token).forEach { cloud.removeDevice(account.uid, token, it.id) }
    }

    private suspend fun deleteRows(uid: String, token: String) {
        var cursor: CloudCursor? = null
        repeat(MAX_PAGES) {
            val page = cloud.pull(uid, token, cursor, BATCH_SIZE)
            cloud.delete(uid, token, page.changes.map { it.row }.filter { it.table != CloudResetMarker.TABLE })
            if (page.next != null) cursor = page.next
            if (page.changes.size < BATCH_SIZE) return
        }
    }

    private fun stopIfReset(download: Download, joined: Boolean) {
        val reset =
            download.changes
                .firstOrNull { it.row.table == CloudResetMarker.TABLE }
                ?.row
                ?.updatedAt ?: return
        val seen = rows.resetNotice.seen()
        rows.resetNotice.mark(reset)
        // A device signing in now has nothing to be warned about: its data joins the cloud as usual.
        if (joined && seen != reset) throw CloudException.WasReset()
    }

    suspend fun devices(): List<CloudDevice> {
        val account = auth.account.value ?: return emptyList()
        return cloud.devices(account.uid, auth.idToken())
    }

    suspend fun removeDevice(deviceId: String) {
        val account = auth.account.value ?: throw CloudException.SignedOut("No account")
        cloud.removeDevice(account.uid, auth.idToken(), deviceId)
        if (deviceId == rows.deviceId()) lastDeviceUpdate = null
    }

    /**
     * Blocks [device] at the rules and drops it from the list. Returns false when the entry has no session yet
     * (written by an older version): it is only removed from the list, which does not block anything.
     */
    suspend fun revokeDevice(device: CloudDevice): Boolean {
        val account = auth.account.value ?: throw CloudException.SignedOut("No account")
        val token = auth.idToken()
        val session = device.session
        if (session == null) {
            cloud.removeDevice(account.uid, token, device.id)
            return false
        }
        cloud.revokeDevice(account.uid, token, device, session, clock.now().toEpochMilliseconds())
        // The Realtime Database cannot read Firestore, so it keeps its own copy. The block that matters is done.
        try {
            signal.revoke(account.uid, session)
        } catch (error: CancellationException) {
            throw error
        } catch (_: Exception) {
            // Without it the device can still see the "something changed" signal, never the data.
        }
        return true
    }

    private suspend fun download(uid: String, token: String, state: SyncProgress?): Download {
        var cursor =
            state?.let { saved ->
                val time = saved.cursorTime
                val name = saved.cursorName
                if (time != null && name != null) CloudCursor(time, name) else null
            }
        val changes = mutableListOf<RemoteChange>()
        // Everything is read before merging, so a child row never arrives in a batch without its parent.
        repeat(MAX_PAGES) {
            val page = cloud.pull(uid, token, cursor, PAGE_SIZE)
            changes += page.changes
            if (page.next != null) cursor = page.next
            if (page.changes.size < PAGE_SIZE) return Download(changes, cursor)
        }
        return Download(changes, cursor)
    }

    private suspend fun upload(uid: String, token: String): Int {
        var uploaded = 0
        repeat(MAX_BATCHES) {
            val batch = io { rows.pending(BATCH_SIZE.toLong()) }
            if (batch.outboxIds.isEmpty()) return uploaded
            try {
                cloud.push(uid, token, rows.deviceId(), rows.schemaVersion, batch.rows)
            } catch (error: CloudException.Server) {
                io { rows.markFailed(batch.outboxIds, error.message.orEmpty()) }
                throw error
            }
            io { rows.markSent(batch.outboxIds, batch.rows) }
            uploaded += batch.rows.size
        }
        return uploaded
    }

    private suspend fun registerDevice(uid: String, token: String) {
        val now = clock.now().toEpochMilliseconds()
        if (lastDeviceUpdate?.let { now - it < DEVICE_REFRESH_MS } == true) return
        cloud.registerDevice(
            uid,
            token,
            CloudDevice(rows.deviceId(), device.name, device.platform, now, authTimeOf(token)),
        )
        lastDeviceUpdate = now
    }

    private suspend fun <T> io(block: () -> T): T = withContext(dispatchers.io) { block() }

    private class Download(
        val changes: List<RemoteChange>,
        val cursor: CloudCursor?,
    )

    private companion object {
        const val PAGE_SIZE = 300
        const val MAX_PAGES = 200

        // Firestore accepts 500 writes per commit; smaller batches keep a failed request cheap to retry.
        const val BATCH_SIZE = 200
        const val MAX_BATCHES = 50
        const val DEVICE_REFRESH_MS = 6 * 60 * 60 * 1000L
    }
}
