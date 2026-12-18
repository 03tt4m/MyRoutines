package it.matteopinna.myroutines.sync.engine

import it.matteopinna.myroutines.core.coroutines.AppDispatchers
import it.matteopinna.myroutines.database.sync.SyncRows
import it.matteopinna.myroutines.sync.remote.CloudException
import it.matteopinna.myroutines.sync.remote.CloudStore
import kotlinx.coroutines.withContext

/** Sends the queue of local changes to the cloud (ADR 0007), a batch at a time. */
internal class SyncUpload(
    private val rows: SyncRows,
    private val cloud: CloudStore,
    private val dispatchers: AppDispatchers,
) {
    suspend fun run(uid: String, token: String): Int {
        var uploaded = 0
        repeat(MAX_BATCHES) {
            val batch = io { rows.pending(BATCH_SIZE.toLong()) }
            if (batch.outboxIds.isEmpty()) return uploaded
            try {
                cloud.push(uid, token, rows.deviceId(), rows.schemaVersion, batch.rows)
            } catch (error: CloudException.Server) {
                io { rows.markFailed(batch.outboxIds, error.message.orEmpty()) }
                if (error.status !in REFUSED) throw error
                // One change the cloud refuses must not hold back the others (nor the Google writers behind them).
                uploaded += oneByOne(uid, token, batch.outboxIds.size, error)
                return@repeat
            }
            io { rows.markSent(batch.outboxIds, batch.rows) }
            uploaded += batch.rows.size
        }
        return uploaded
    }

    /** Sends the queue entry by entry; the one refused alone is set aside. Rethrows if every one of them is. */
    private suspend fun oneByOne(uid: String, token: String, entries: Int, first: CloudException.Server): Int {
        var sent = 0
        var refused = 0
        repeat(entries) {
            val single = io { rows.pending(1) }
            if (single.outboxIds.isEmpty()) return sent
            try {
                cloud.push(uid, token, rows.deviceId(), rows.schemaVersion, single.rows)
            } catch (error: CloudException.Server) {
                if (error.status !in REFUSED) throw error
                io { rows.markRejected(single.outboxIds, error.message.orEmpty()) }
                refused++
                return@repeat
            }
            io { rows.markSent(single.outboxIds, single.rows) }
            sent += single.rows.size
        }
        // Nothing went through: it is not one bad change, so nothing is set aside as if it were.
        if (sent == 0 && refused > 0) {
            io { rows.retryRejected() }
            throw first
        }
        return sent
    }

    private suspend fun <T> io(block: () -> T): T = withContext(dispatchers.io) { block() }

    companion object {
        // Firestore accepts 500 writes per commit; smaller batches keep a failed request cheap to retry.
        const val BATCH_SIZE = 200
        private const val MAX_BATCHES = 50

        // Invalid content or a document too large: the answers that blame the change itself.
        private val REFUSED = setOf(400, 413)
    }
}
