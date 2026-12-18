package it.matteopinna.myroutines.database.sync

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToOne
import app.cash.sqldelight.db.QueryResult
import it.matteopinna.myroutines.core.coroutines.AppDispatchers
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import kotlinx.coroutines.flow.Flow

/** What the upload queue holds: what can be sent, what is set aside, and the retry of the latter. */
interface SyncQueueStatus {
    fun pendingCount(): Long

    fun observePendingCount(): Flow<Long>

    fun observeUnsentCount(): Flow<Long>

    fun observeRejectedCount(): Flow<Long>

    fun retryRejected(): QueryResult<Long>
}

internal class SqlSyncQueueStatus(
    private val database: MyRoutinesDatabase,
    private val dispatchers: AppDispatchers,
) : SyncQueueStatus {
    /** Changes that can be sent now: the ones the cloud refused and set aside do not count. */
    override fun pendingCount(): Long = database.syncOutboxQueries.countSendable().executeAsOne()

    override fun observePendingCount(): Flow<Long> =
        database.syncOutboxQueries
            .countSendable()
            .asFlow()
            .mapToOne(dispatchers.io)

    /** Everything not yet in the cloud, the changes set aside included. */
    override fun observeUnsentCount(): Flow<Long> =
        database.syncOutboxQueries
            .countPending()
            .asFlow()
            .mapToOne(dispatchers.io)

    override fun observeRejectedCount(): Flow<Long> =
        database.syncOutboxQueries
            .countRejected()
            .asFlow()
            .mapToOne(dispatchers.io)

    /** A manual sync tries the changes set aside once more. */
    override fun retryRejected() = database.syncOutboxQueries.retryRejected()
}
