package it.matteopinna.myroutines.sync.engine

import it.matteopinna.myroutines.core.coroutines.AppDispatchers
import it.matteopinna.myroutines.database.sync.RemoteChange
import it.matteopinna.myroutines.database.sync.SyncProgress
import it.matteopinna.myroutines.database.sync.SyncRows
import it.matteopinna.myroutines.sync.remote.CloudCursor
import it.matteopinna.myroutines.sync.remote.CloudStore
import kotlinx.coroutines.withContext

internal class Download(
    val changes: List<RemoteChange>,
    val cursor: CloudCursor?,
)

/**
 * Reads the cloud from a cursor. Everything is read before merging, so a child row never arrives in a batch
 * without its parent. A full download is kept page by page on the device: cut short by the quota or the
 * network, the next pass goes on from the last page instead of reading the whole cloud again (E-A1-4).
 */
internal class SyncDownload(
    private val rows: SyncRows,
    private val cloud: CloudStore,
    private val dispatchers: AppDispatchers,
) {
    suspend fun changesSince(uid: String, token: String, state: SyncProgress): Download {
        var cursor = state.cursorTime?.let { time -> state.cursorName?.let { CloudCursor(time, it) } }
        val changes = mutableListOf<RemoteChange>()
        repeat(MAX_PAGES) {
            val page = cloud.pull(uid, token, cursor, PAGE_SIZE)
            changes += page.changes
            if (page.next != null) cursor = page.next
            if (page.changes.size < PAGE_SIZE) return Download(changes, cursor)
        }
        return Download(changes, cursor)
    }

    /** Every document of the account. The pages stay until [finished], after the merge. */
    suspend fun everything(uid: String, token: String): Download {
        var cursor = io { rows.staged.begin(uid, rows.schemaVersion) }?.let { (time, name) -> CloudCursor(time, name) }
        do {
            val page = cloud.pull(uid, token, cursor, PAGE_SIZE)
            val next = page.next
            if (next != null) cursor = next
            io { rows.staged.savePage(page.changes, cursor?.time, cursor?.name) }
        } while (page.changes.size == PAGE_SIZE && next != null)
        return Download(io { rows.staged.changes() }, cursor)
    }

    fun finished() = rows.staged.clear()

    private suspend fun <T> io(block: () -> T): T = withContext(dispatchers.io) { block() }

    private companion object {
        const val PAGE_SIZE = 300
        const val MAX_PAGES = 200
    }
}
