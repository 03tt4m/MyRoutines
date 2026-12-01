package it.matteopinna.myroutines.database.sync

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import app.cash.sqldelight.coroutines.mapToOne
import app.cash.sqldelight.db.SqlDriver
import it.matteopinna.myroutines.core.coroutines.AppDispatchers
import it.matteopinna.myroutines.core.id.IdGenerator
import it.matteopinna.myroutines.database.DeviceIdentity
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import it.matteopinna.myroutines.database.SyncOperation
import it.matteopinna.myroutines.database.SyncOutbox
import it.matteopinna.myroutines.database.Sync_conflict
import it.matteopinna.myroutines.database.backup.SqliteTables
import it.matteopinna.myroutines.database.trash.Purger
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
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
    private val outbox: SyncOutbox,
    private val ids: IdGenerator,
    private val clock: Clock,
    private val dispatchers: AppDispatchers,
    private val sharedSettings: () -> Set<String>,
    private val reconcilers: () -> List<SyncReconciler> = { emptyList() },
) {
    private val tables = SqliteTables(driver)
    private val purger = Purger(database, tables)
    private val deviceId: String by lazy { deviceIdentity.deviceId() }

    fun deviceId(): String = deviceId

    val schemaVersion: Long get() = MyRoutinesDatabase.Schema.version

    private val keyColumns: Map<String, String> by lazy {
        tables
            .dataTables()
            .filter { it !in DEVICE_LOCAL }
            .mapNotNull { table ->
                tables.primaryKey(table)?.takeIf { tables.columns(table)[it] == "TEXT" }?.let {
                    table to
                        it
                }
            }.toMap()
    }

    /**
     * Tables shared across devices: a single text primary key (an integer key would clash between devices)
     * and not device-local. Settings take part only for the keys declared shared.
     */
    fun syncedTables(): Set<String> = keyColumns.keys

    private fun key(table: String): String = keyColumns.getValue(table)

    /** Settings rows travel only for shared keys; every other row of a synced table does. */
    private fun isShared(table: String, id: String): Boolean = table != SETTINGS || id in sharedSettings()

    /** The next changes to upload, one snapshot per row however many times it changed. */
    fun pending(limit: Long): OutgoingBatch =
        database.transactionWithResult {
            val entries = database.syncOutboxQueries.selectSendable(limit).executeAsList()
            val synced = syncedTables()
            val rows =
                entries
                    .distinctBy { it.entity_type to it.entity_id }
                    .filter { it.entity_type in synced && isShared(it.entity_type, it.entity_id) }
                    .mapNotNull { entry -> readRow(entry.entity_type, entry.entity_id) }
            OutgoingBatch(rows, entries.map { it.id })
        }

    /** Removes uploaded entries. Newer entries for the same rows stay and go next time. */
    fun markSent(outboxIds: List<Long>) {
        database.transaction { outboxIds.forEach { database.syncOutboxQueries.deleteById(it) } }
    }

    fun markFailed(outboxIds: List<Long>, error: String) {
        database.transaction { outboxIds.forEach { database.syncOutboxQueries.markFailed(error, it) } }
    }

    fun pendingCount(): Long = database.syncOutboxQueries.countPending().executeAsOne()

    fun observePendingCount(): Flow<Long> =
        database.syncOutboxQueries
            .countPending()
            .asFlow()
            .mapToOne(dispatchers.io)

    /**
     * Applies downloaded rows in one transaction, so a failure changes nothing. Returns what happened;
     * [seen] collects the remote version of every row, used by [enqueueAll] to skip identical rows.
     */
    fun apply(changes: List<RemoteChange>, seen: MutableMap<String, SyncRow>? = null): ApplyReport {
        if (changes.isEmpty()) return ApplyReport()
        val synced = syncedTables()
        var applied = 0
        var conflicts = 0
        var skipped = 0
        val touched = mutableSetOf<String>()
        val written = mutableMapOf<String, MutableSet<String>>()
        database.transaction {
            tables.execute("PRAGMA defer_foreign_keys = ON")
            for (change in changes) {
                val remote = change.row
                if (remote.table !in synced || !isShared(remote.table, remote.id)) {
                    skipped++
                    continue
                }
                seen?.put(remote.key, remote)
                // A row deleted for good never comes back, nor does one that only exists inside it (ADR 0014).
                if (remote.table != Purger.MARKERS && purger.isPurged(remote.table, remote.id)) {
                    skipped++
                    continue
                }
                val cleaned = purger.detach(remote.table, remote.row)
                if (cleaned == null) {
                    skipped++
                    continue
                }
                when (merge(change, if (cleaned == remote.row) remote else remote.copy(row = cleaned))) {
                    MergeResult.APPLIED -> {
                        applied++
                        touched += remote.table
                        written.getOrPut(remote.table) { mutableSetOf() } += remote.id
                    }

                    MergeResult.CONFLICT_APPLIED -> {
                        applied++
                        conflicts++
                        touched += remote.table
                        written.getOrPut(remote.table) { mutableSetOf() } += remote.id
                    }

                    MergeResult.CONFLICT_KEPT -> {
                        conflicts++
                    }

                    MergeResult.UNCHANGED -> {
                        Unit
                    }
                }
            }
            // Another device deleted these for good: do the same here, with what depends on them.
            written[Purger.MARKERS]?.forEach { marker ->
                val purged = database.purgedRowQueries.selectById(marker).executeAsOneOrNull() ?: return@forEach
                purger.purge(purged.entity_type, purged.entity_id, purged.purged_at).forEach {
                    touched += Purger.split(it).first
                }
            }
            conflicts += removeOrphans()
            if (written.isNotEmpty()) reconcilers().forEach { it.afterApply(written) }
        }
        if (touched.isNotEmpty()) driver.notifyListeners(*(touched + NOTIFIED).toTypedArray())
        return ApplyReport(applied, conflicts, skipped)
    }

    /** Queues every synced row not already identical in the cloud: the first sync of an account or after a restore. */
    fun enqueueAll(remote: Map<String, SyncRow>) {
        database.transaction {
            for (table in syncedTables()) {
                for (data in tables.read(table).rows.map { values ->
                    tables
                        .columns(table)
                        .keys
                        .zip(values)
                        .toMap()
                }) {
                    val row = toSyncRow(table, data)
                    val cloud = remote[row.key]
                    if (cloud != null && cloud.updatedAt == row.updatedAt && cloud.version == row.version) continue
                    record(row)
                }
            }
        }
        driver.notifyListeners("sync_outbox")
    }

    // --- Sync progress -------------------------------------------------------------------------

    fun state(): SyncProgress? =
        database.syncStateQueries.select().executeAsOneOrNull()?.let {
            SyncProgress(it.account_id, it.cursor_time, it.cursor_name, it.schema_version, it.last_success_at)
        }

    /** Starts from scratch for [accountId]: everything is downloaded again and the local rows are offered for upload. */
    fun startOver(accountId: String) {
        database.syncStateQueries.start(accountId, schemaVersion, now())
    }

    fun saveCursor(time: String, name: String) {
        database.syncStateQueries.saveCursor(time, name, now())
    }

    fun markSuccess() {
        database.syncStateQueries.markSuccess(now(), now())
    }

    fun forget() {
        database.syncStateQueries.clear()
    }

    /** Set by a restore from backup: the restored rows must all be uploaded again. */
    fun fullResyncRequested(): Boolean =
        database.appSettingQueries.selectValue(KEY_FULL_RESYNC).executeAsOneOrNull() == "true"

    fun clearFullResync() {
        database.appSettingQueries.upsert(KEY_FULL_RESYNC, "false", now())
    }

    // --- Conflicts -----------------------------------------------------------------------------

    fun observeConflicts(): Flow<List<SyncConflict>> =
        database.syncConflictQueries
            .selectOpen()
            .asFlow()
            .mapToList(dispatchers.io)
            .map { rows -> rows.map(::toConflict) }

    private fun toConflict(row: Sync_conflict): SyncConflict =
        SyncConflict(
            id = row.id,
            table = row.entity_type,
            rowId = row.entity_id,
            loser = ConflictSide.valueOf(row.loser),
            reason = ConflictReason.valueOf(row.reason),
            createdAt = row.created_at,
            title = titleOf(json.parseToJsonElement(row.loser_row).jsonObject),
        )

    /** Brings the losing version back as a new local change, which then syncs normally. */
    fun restore(conflictId: String) {
        database.transaction {
            val conflict =
                database.syncConflictQueries.selectById(conflictId).executeAsOneOrNull() ?: return@transaction
            val table = conflict.entity_type
            if (table !in syncedTables()) return@transaction
            val saved = json.parseToJsonElement(conflict.loser_row).jsonObject.mapValues { it.value.jsonPrimitive }
            val current = tables.readRow(table, key(table), conflict.entity_id)
            val version = maxOf(current?.long(VERSION) ?: 0, saved.long(VERSION) ?: 0) + 1
            val restored =
                saved.toMutableMap().apply {
                    if (containsKey(UPDATED_AT) ||
                        current?.containsKey(UPDATED_AT) == true
                    ) {
                        put(UPDATED_AT, JsonPrimitive(now()))
                    }
                    if (containsKey(VERSION) ||
                        current?.containsKey(VERSION) == true
                    ) {
                        put(VERSION, JsonPrimitive(version))
                    }
                }
            tables.execute("PRAGMA defer_foreign_keys = ON")
            tables.upsert(table, key(table), restored)
            record(toSyncRow(table, restored))
            database.syncConflictQueries.resolve(now(), conflictId)
            driver.notifyListeners(table, *NOTIFIED)
        }
    }

    fun dismiss(conflictId: String) {
        database.syncConflictQueries.resolve(now(), conflictId)
    }

    fun dismissAll() {
        database.syncConflictQueries.resolveAll(now())
    }

    // --- Merge ---------------------------------------------------------------------------------

    private fun merge(change: RemoteChange, remote: SyncRow): MergeResult {
        val local = tables.readRow(remote.table, key(remote.table), remote.id)
        if (local == null) return insert(remote)
        val localRow = toSyncRow(remote.table, local)
        if (sameData(localRow.row, remote.row)) return MergeResult.UNCHANGED
        val pending = database.syncOutboxQueries.countForEntity(remote.table, remote.id).executeAsOne() > 0
        // Rows without updated_at are append-only history: the first copy stays.
        if (localRow.updatedAt == null) return MergeResult.UNCHANGED
        val remoteWins = compare(remote, change.deviceId, localRow) > 0
        return if (remoteWins) {
            if (pending) {
                saveConflict(
                    remote.table,
                    remote.id,
                    ConflictSide.LOCAL,
                    ConflictReason.CONCURRENT_EDIT,
                    localRow,
                    remote,
                )
            }
            database.syncOutboxQueries.deleteForEntity(remote.table, remote.id)
            if (!write(remote)) return MergeResult.CONFLICT_KEPT
            if (pending) MergeResult.CONFLICT_APPLIED else MergeResult.APPLIED
        } else {
            when {
                // Another device edited the same row while this one had unsent changes: ours stays, theirs is kept aside.
                pending && change.deviceId != deviceId -> {
                    saveConflict(
                        remote.table,
                        remote.id,
                        ConflictSide.REMOTE,
                        ConflictReason.CONCURRENT_EDIT,
                        remote,
                        localRow,
                    )
                    MergeResult.CONFLICT_KEPT
                }

                pending -> {
                    MergeResult.UNCHANGED
                }

                // The cloud holds an older copy and nothing is queued: upload ours again so devices converge.
                else -> {
                    record(localRow)
                    MergeResult.UNCHANGED
                }
            }
        }
    }

    private fun insert(remote: SyncRow): MergeResult =
        if (write(
                remote,
            )
        ) {
            MergeResult.APPLIED
        } else {
            MergeResult.CONFLICT_KEPT
        }

    /** Writes a remote row; a unique-constraint clash keeps the local data and records the remote one. */
    private fun write(remote: SyncRow): Boolean =
        try {
            tables.upsert(remote.table, key(remote.table), remote.row.mapValues { it.value.jsonPrimitive })
            true
        } catch (error: Exception) {
            if (!isConstraint(error)) throw error
            saveConflict(remote.table, remote.id, ConflictSide.REMOTE, ConflictReason.CONSTRAINT, remote, null)
            false
        }

    /** Rows whose parent never arrived are taken out again and kept as conflicts, so the commit can succeed. */
    private fun removeOrphans(): Int {
        var removed = 0
        repeat(MAX_ORPHAN_PASSES) {
            val orphans = tables.orphans().distinct()
            if (orphans.isEmpty()) return removed
            for ((table, rowid) in orphans) {
                val column = keyColumns[table] ?: continue
                val id = tables.keyOfRowid(table, column, rowid) ?: continue
                val data = tables.readRow(table, column, id) ?: continue
                saveConflict(
                    table,
                    id,
                    ConflictSide.REMOTE,
                    ConflictReason.MISSING_PARENT,
                    toSyncRow(table, data),
                    null,
                )
                tables.delete(table, column, id)
                removed++
            }
        }
        return removed
    }

    private fun compare(remote: SyncRow, remoteDevice: String, local: SyncRow): Int {
        val byTime = (remote.updatedAt ?: 0).compareTo(local.updatedAt ?: 0)
        if (byTime != 0) return byTime
        val byVersion = (remote.version ?: 0).compareTo(local.version ?: 0)
        if (byVersion != 0) return byVersion
        // Same instant and version on two devices: the higher device ID wins everywhere, so all devices agree.
        return remoteDevice.compareTo(deviceId)
    }

    private fun saveConflict(
        table: String,
        id: String,
        loser: ConflictSide,
        reason: ConflictReason,
        loserRow: SyncRow,
        winnerRow: SyncRow?,
    ) {
        database.syncConflictQueries.insert(
            id = ids.newId(),
            entity_type = table,
            entity_id = id,
            loser = loser.name,
            reason = reason.name,
            loser_row = loserRow.row.toString(),
            winner_row = winnerRow?.row?.toString(),
            created_at = now(),
        )
    }

    private fun record(row: SyncRow) {
        outbox.record(
            entityType = row.table,
            entityId = row.id,
            entityVersion = row.version ?: row.updatedAt ?: now(),
            operation = if (row.deleted) SyncOperation.DELETE else SyncOperation.UPSERT,
            payload = row.row.toString(),
            payloadVersion = schemaVersion,
        )
    }

    private fun readRow(table: String, id: String): SyncRow? =
        tables.readRow(table, key(table), id)?.let { toSyncRow(table, it) }

    private fun sameData(local: JsonObject, remote: JsonObject): Boolean =
        remote.all { (column, value) ->
            local[column] ==
                value ||
                column !in local
        }

    private fun now(): Long = clock.now().toEpochMilliseconds()

    companion object {
        private const val SETTINGS = "app_setting"
        private const val UPDATED_AT = "updated_at"
        private const val VERSION = "version"
        private const val DELETED_AT = "deleted_at"
        private const val MAX_ORPHAN_PASSES = 5
        private const val KEY_FULL_RESYNC = "sync.full_resync_required"

        /** Device-local even with a text key: notification history belongs to the device that showed it. */
        private val DEVICE_LOCAL = setOf("notification_entry")

        /** Queries that read sync tables directly, refreshed after a merge. */
        private val NOTIFIED = arrayOf("sync_outbox", "sync_conflict")

        private val TITLE_COLUMNS = listOf("title", "name", "text", "label")

        private val json = Json

        private fun SyncRows.toSyncRow(table: String, data: Map<String, JsonPrimitive>): SyncRow =
            SyncRow(
                table = table,
                id = data.getValue(key(table)).content,
                updatedAt = data.long(UPDATED_AT),
                version = data.long(VERSION),
                deleted = data[DELETED_AT]?.longOrNull != null,
                row = JsonObject(data),
            )

        private fun Map<String, JsonPrimitive>.long(column: String): Long? = this[column]?.longOrNull

        private fun titleOf(row: JsonObject): String? =
            TITLE_COLUMNS.firstNotNullOfOrNull { column -> row[column]?.jsonPrimitive?.takeIf { it.isString }?.content }

        private fun isConstraint(error: Throwable): Boolean =
            generateSequence(error) { it.cause }.any { it.message.orEmpty().contains("constraint", ignoreCase = true) }
    }

    private enum class MergeResult { APPLIED, CONFLICT_APPLIED, CONFLICT_KEPT, UNCHANGED }
}

/** A whole row as it travels: [row] maps every column to its value. */
data class SyncRow(
    val table: String,
    val id: String,
    val updatedAt: Long?,
    val version: Long?,
    val deleted: Boolean,
    val row: JsonObject,
) {
    val key: String get() = "$table/$id"
}

data class RemoteChange(
    val row: SyncRow,
    val deviceId: String,
)

data class OutgoingBatch(
    val rows: List<SyncRow>,
    val outboxIds: List<Long>,
)

data class ApplyReport(
    val applied: Int = 0,
    val conflicts: Int = 0,
    val skipped: Int = 0,
)

data class SyncProgress(
    val accountId: String,
    val cursorTime: String?,
    val cursorName: String?,
    val schemaVersion: Long,
    val lastSuccessAt: Long?,
)

enum class ConflictSide { LOCAL, REMOTE }

enum class ConflictReason { CONCURRENT_EDIT, CONSTRAINT, MISSING_PARENT }

data class SyncConflict(
    val id: String,
    val table: String,
    val rowId: String,
    val loser: ConflictSide,
    val reason: ConflictReason,
    val createdAt: Long,
    val title: String?,
)
