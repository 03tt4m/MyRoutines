package it.matteopinna.myroutines.database.sync

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToOne
import app.cash.sqldelight.db.SqlDriver
import it.matteopinna.myroutines.core.coroutines.AppDispatchers
import it.matteopinna.myroutines.core.id.IdGenerator
import it.matteopinna.myroutines.core.storage.SharedSettings
import it.matteopinna.myroutines.database.DeviceIdentity
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import it.matteopinna.myroutines.database.SyncOutbox
import it.matteopinna.myroutines.database.backup.SqliteTables
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlin.time.Clock

/**
 * The local half of the sync (ADR 0007). Rows travel as whole snapshots, column to value, so every
 * table with a text `id` syncs without per-entity code. Merges are last-writer-wins on `updated_at`,
 * then `version`, then device ID; a local change that loses is kept in `sync_conflict`.
 */
class SyncRows internal constructor(
    private val database: MyRoutinesDatabase,
    private val driver: SqlDriver,
    private val deviceIdentity: DeviceIdentity,
    outbox: SyncOutbox,
    ids: IdGenerator,
    clock: Clock,
    private val dispatchers: AppDispatchers,
    sharedSettings: () -> SharedSettings,
    reconcilers: () -> List<SyncReconciler> = { emptyList() },
) {
    private val tables = SqliteTables(driver)
    private val rows = SyncTableRows(tables, outbox, clock, sharedSettings)
    private val deviceId: String by lazy { deviceIdentity.deviceId() }

    /** Columns of newer versions, kept aside until this one knows them (ADR 0021). */
    val extraColumns = SyncExtraStore(database, driver, rows)
    private val merger = SyncMerger(database, driver, rows, ids, clock, { deviceId }, reconcilers, extraColumns)
    private val bases = SyncBaseStore(database)
    private val conflicts = SyncConflictStore(database, driver, rows, clock, dispatchers)
    private val progress = SyncProgressStore(database, clock)

    fun deviceId(): String = deviceId

    val schemaVersion: Long get() = rows.schemaVersion

    /**
     * Tables shared across devices: a single text primary key (an integer key would clash between devices)
     * and not device-local. Settings take part only for the keys declared shared.
     */
    fun syncedTables(): Set<String> = rows.syncedTables()

    /** The next changes to upload, one snapshot per row however many times it changed. */
    fun pending(limit: Long): OutgoingBatch =
        database.transactionWithResult {
            val entries = database.syncOutboxQueries.selectSendable(limit).executeAsList()
            val synced = rows.syncedTables()
            val rows =
                entries
                    .distinctBy { it.entity_type to it.entity_id }
                    .filter { it.entity_type in synced && rows.isShared(it.entity_type, it.entity_id) }
                    .mapNotNull { entry ->
                        rows.readRow(entry.entity_type, entry.entity_id)?.let(extraColumns::complete)
                    }
            OutgoingBatch(rows, entries.map { it.id })
        }

    /** Removes uploaded entries. Newer entries for the same rows stay and go next time. */
    fun markSent(outboxIds: List<Long>, sent: List<SyncRow> = emptyList()) {
        database.transaction {
            outboxIds.forEach { database.syncOutboxQueries.deleteById(it) }
            // What was set aside for these rows is superseded by the copy that has just gone through.
            sent.forEach { database.syncOutboxQueries.deleteRejectedForEntity(it.table, it.id) }
            sent.forEach(bases::save)
        }
    }

    fun markFailed(outboxIds: List<Long>, error: String) {
        database.transaction { outboxIds.forEach { database.syncOutboxQueries.markFailed(error, it) } }
    }

    /** Changes that can be sent now: the ones the cloud refused and set aside do not count. */
    fun pendingCount(): Long = database.syncOutboxQueries.countSendable().executeAsOne()

    fun observePendingCount(): Flow<Long> =
        database.syncOutboxQueries
            .countSendable()
            .asFlow()
            .mapToOne(dispatchers.io)

    /** Everything not yet in the cloud, the changes set aside included. */
    fun observeUnsentCount(): Flow<Long> =
        database.syncOutboxQueries
            .countPending()
            .asFlow()
            .mapToOne(dispatchers.io)

    fun observeRejectedCount(): Flow<Long> =
        database.syncOutboxQueries
            .countRejected()
            .asFlow()
            .mapToOne(dispatchers.io)

    /** The cloud refused these even alone: they stay out of the queue, and out of the way of the others. */
    fun markRejected(outboxIds: List<Long>, error: String) {
        database.transaction { outboxIds.forEach { database.syncOutboxQueries.markRejected(error, it) } }
    }

    /** A manual sync tries the changes set aside once more. */
    fun retryRejected() = database.syncOutboxQueries.retryRejected()

    /**
     * Applies downloaded rows in one transaction, so a failure changes nothing. Returns what happened;
     * [seen] collects the remote version of every row, used by [enqueueAll] to skip identical rows;
     * [afterUpgrade] is true for the full pass after a change of schema.
     */
    fun apply(
        changes: List<RemoteChange>,
        seen: MutableMap<String, SyncRow>? = null,
        afterUpgrade: Boolean = false,
    ): ApplyReport = merger.apply(changes, seen, afterUpgrade)

    /** Queues every synced row not already identical in the cloud: the first sync of an account or after a restore. */
    fun enqueueAll(remote: Map<String, SyncRow>) {
        database.transaction {
            for (table in rows.syncedTables()) {
                for (data in tables.read(table).rows.map { values ->
                    tables
                        .columns(table)
                        .keys
                        .zip(values)
                        .toMap()
                }) {
                    val row = rows.toSyncRow(table, data)
                    val cloud = remote[row.key]
                    if (cloud != null && cloud.updatedAt == row.updatedAt && cloud.version == row.version) continue
                    rows.record(row)
                }
            }
        }
        driver.notifyListeners("sync_outbox")
    }

    // --- Sync progress -------------------------------------------------------------------------

    fun state(): SyncProgress? = progress.state()

    /** Starts from scratch for [accountId]: everything is downloaded again and local rows are offered for upload. */
    fun startOver(accountId: String) = progress.startOver(accountId, schemaVersion)

    fun saveCursor(time: String, name: String) = progress.saveCursor(time, name)

    fun markSuccess() = progress.markSuccess()

    fun forget() {
        bases.clear()
        progress.forget()
    }

    /** Set by a restore from backup: the restored rows must all be uploaded again. */
    fun fullResyncRequested(): Boolean = progress.fullResyncRequested()

    fun clearFullResync() = progress.clearFullResync()

    /** The latest deletion of the cloud data this device knows about. */
    val resetNotice = CloudResetNotice(database, clock)

    // --- Conflicts -----------------------------------------------------------------------------

    fun observeConflicts(): Flow<List<SyncConflict>> = conflicts.observeConflicts()

    /** Brings the losing version back as a new local change, which then syncs normally. */
    fun restore(conflictId: String) = conflicts.restore(conflictId)

    fun dismiss(conflictId: String) = conflicts.dismiss(conflictId)

    fun dismissAll() = conflicts.dismissAll()
}
