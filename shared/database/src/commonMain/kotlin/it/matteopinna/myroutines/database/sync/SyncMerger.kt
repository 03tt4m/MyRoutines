package it.matteopinna.myroutines.database.sync

import app.cash.sqldelight.db.SqlDriver
import it.matteopinna.myroutines.core.id.IdGenerator
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import it.matteopinna.myroutines.database.trash.Purger
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlin.time.Clock

private enum class MergeResult { APPLIED, CONFLICT_APPLIED, CONFLICT_KEPT, UNCHANGED }

/** What a batch of downloaded rows did. */
private class MergeTally {
    var applied = 0
    var conflicts = 0
    var skipped = 0
    val touched = mutableSetOf<String>()
    val written = mutableMapOf<String, MutableSet<String>>()

    fun count(result: MergeResult, remote: SyncRow) {
        if (result == MergeResult.CONFLICT_APPLIED || result == MergeResult.CONFLICT_KEPT) conflicts++
        if (result == MergeResult.APPLIED || result == MergeResult.CONFLICT_APPLIED) {
            applied++
            touched += remote.table
            written.getOrPut(remote.table) { mutableSetOf() } += remote.id
        }
    }
}

/** Applies downloaded rows to the local tables: last writer wins, and what loses is kept aside (ADR 0007). */
internal class SyncMerger(
    private val database: MyRoutinesDatabase,
    private val driver: SqlDriver,
    private val rows: SyncTableRows,
    ids: IdGenerator,
    clock: Clock,
    private val deviceId: () -> String,
    private val reconcilers: () -> List<SyncReconciler>,
    private val extras: SyncExtraStore,
) {
    private val tables = rows.tables
    private val conflicts = SyncConflictWriter(database, rows, ids, clock)
    private val purger = Purger(database, tables)
    private val bases = SyncBaseStore(database)

    /**
     * Applies the rows in one transaction, so a failure changes nothing. Returns what happened;
     * [seen] collects the remote version of every row. [afterUpgrade] marks the full pass after an update of the
     * app changed the schema (ADR 0021).
     */
    fun apply(changes: List<RemoteChange>, seen: MutableMap<String, SyncRow>?, afterUpgrade: Boolean): ApplyReport {
        if (changes.isEmpty()) return ApplyReport()
        val synced = rows.syncedTables()
        val tally = MergeTally()
        database.transaction {
            tables.execute("PRAGMA defer_foreign_keys = ON")
            for (change in changes) {
                val remote = change.row
                val known = remote.table in synced && rows.isShared(remote.table, remote.id)
                if (known) seen?.put(remote.key, remote)
                val accepted = if (known) accept(remote) else null
                if (accepted == null) {
                    tally.skipped++
                    continue
                }
                extras.keep(accepted)
                tally.count(merge(change, accepted, afterUpgrade), remote)
                bases.save(accepted)
            }
            applyPurges(tally)
            tally.conflicts += conflicts.removeOrphans()
            if (tally.written.isNotEmpty()) reconcilers().forEach { it.afterApply(tally.written) }
        }
        if (tally.touched.isNotEmpty()) driver.notifyListeners(*(tally.touched + SYNC_NOTIFIED).toTypedArray())
        return ApplyReport(tally.applied, tally.conflicts, tally.skipped)
    }

    /** The row as it may be merged, or null: a row deleted for good never comes back, nor what only lives in it. */
    private fun accept(remote: SyncRow): SyncRow? {
        if (remote.table != Purger.MARKERS && purger.isPurged(remote.table, remote.id)) return null
        val cleaned = purger.detach(remote.table, remote.row) ?: return null
        return if (cleaned == remote.row) remote else remote.copy(row = cleaned)
    }

    /** Another device deleted these for good: do the same here, with what depends on them (ADR 0014). */
    private fun applyPurges(tally: MergeTally) {
        tally.written[Purger.MARKERS]?.forEach { marker ->
            val purged = database.purgedRowQueries.selectById(marker).executeAsOneOrNull() ?: return@forEach
            purger.purge(purged.entity_type, purged.entity_id, purged.purged_at).forEach {
                tally.touched += Purger.split(it).first
            }
        }
    }

    private fun merge(change: RemoteChange, remote: SyncRow, afterUpgrade: Boolean): MergeResult {
        val local = tables.readRow(remote.table, rows.key(remote.table), remote.id)
        if (local == null) return insert(remote)
        val localRow = rows.toSyncRow(remote.table, local)
        if (sameData(localRow.row, remote.row)) return MergeResult.UNCHANGED
        val pending = database.syncOutboxQueries.countForEntity(remote.table, remote.id).executeAsOne() > 0
        // The same revision differs after an upgrade only in the columns the old version did not have: with nothing
        // queued, the cloud copy is the complete one.
        val cloudCompletes = afterUpgrade && !pending && sameRevision(remote, localRow)
        // Rows without updated_at are append-only history: the first copy stays.
        if (localRow.updatedAt == null && !cloudCompletes) return MergeResult.UNCHANGED
        if (pending && change.deviceId != deviceId()) {
            val base = bases.read(remote.table, remote.id)
            if (base != null) return mergeFields(change, remote, localRow, base)
        }
        val remoteWins = cloudCompletes || compare(remote, change.deviceId, localRow) > 0
        return if (remoteWins) takeRemote(remote, localRow, pending) else keepLocal(change, remote, localRow, pending)
    }

    /** Both sides edited the row: each column goes to who changed it, the usual winner where both did. */
    private fun mergeFields(
        change: RemoteChange,
        remote: SyncRow,
        local: SyncRow,
        base: JsonObject,
    ): MergeResult {
        val remoteWins = compare(remote, change.deviceId, local) > 0
        val winner = if (remoteWins) remote else local
        val loser = if (remoteWins) local else remote
        val result = FieldMerge.merge(remote.table, base, winner.row, loser.row)
        val merged = rows.toSyncRow(remote.table, result.row.mapValues { it.value.jsonPrimitive })
        if (result.overlapped) {
            val side = if (remoteWins) ConflictSide.LOCAL else ConflictSide.REMOTE
            conflicts.save(remote.table, remote.id, side, ConflictReason.CONCURRENT_EDIT, loser, winner)
        }
        database.syncOutboxQueries.deleteForEntity(remote.table, remote.id)
        if (!write(merged)) return MergeResult.CONFLICT_KEPT
        rows.record(merged)
        return if (result.overlapped) MergeResult.CONFLICT_APPLIED else MergeResult.APPLIED
    }

    private fun takeRemote(remote: SyncRow, local: SyncRow, pending: Boolean): MergeResult {
        if (pending) {
            val reason = ConflictReason.CONCURRENT_EDIT
            conflicts.save(remote.table, remote.id, ConflictSide.LOCAL, reason, local, remote)
        }
        database.syncOutboxQueries.deleteForEntity(remote.table, remote.id)
        if (!write(remote)) return MergeResult.CONFLICT_KEPT
        return if (pending) MergeResult.CONFLICT_APPLIED else MergeResult.APPLIED
    }

    private fun keepLocal(change: RemoteChange, remote: SyncRow, local: SyncRow, pending: Boolean): MergeResult =
        when {
            // Another device edited the same row while this one had unsent changes: ours stays, theirs is kept aside.
            pending && change.deviceId != deviceId() -> {
                val reason = ConflictReason.CONCURRENT_EDIT
                conflicts.save(remote.table, remote.id, ConflictSide.REMOTE, reason, remote, local)
                MergeResult.CONFLICT_KEPT
            }

            pending -> {
                MergeResult.UNCHANGED
            }

            // The cloud holds an older copy and nothing is queued: upload ours again so devices converge.
            else -> {
                rows.record(local)
                MergeResult.UNCHANGED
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
            tables.upsert(remote.table, rows.key(remote.table), remote.row.mapValues { it.value.jsonPrimitive })
            true
        } catch (
            @Suppress("TooGenericExceptionCaught") error: Exception,
        ) {
            if (!isConstraint(error)) throw error
            conflicts.save(remote.table, remote.id, ConflictSide.REMOTE, ConflictReason.CONSTRAINT, remote, null)
            false
        }

    private fun sameRevision(remote: SyncRow, local: SyncRow): Boolean =
        remote.updatedAt == local.updatedAt && remote.version == local.version

    private fun compare(remote: SyncRow, remoteDevice: String, local: SyncRow): Int {
        val byTime = (remote.updatedAt ?: 0).compareTo(local.updatedAt ?: 0)
        if (byTime != 0) return byTime
        val byVersion = (remote.version ?: 0).compareTo(local.version ?: 0)
        if (byVersion != 0) return byVersion
        // Same instant and version on two devices: the higher device ID wins everywhere, so all devices agree.
        return remoteDevice.compareTo(deviceId())
    }

    private fun sameData(local: JsonObject, remote: JsonObject): Boolean =
        remote.all { (column, value) ->
            local[column] ==
                value ||
                column !in local
        }
}
