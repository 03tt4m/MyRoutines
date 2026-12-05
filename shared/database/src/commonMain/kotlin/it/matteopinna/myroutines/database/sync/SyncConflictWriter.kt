package it.matteopinna.myroutines.database.sync

import it.matteopinna.myroutines.core.id.IdGenerator
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import kotlin.time.Clock

private const val MAX_ORPHAN_PASSES = 5

/** Keeps aside the rows a merge could not or should not apply. */
internal class SyncConflictWriter(
    private val database: MyRoutinesDatabase,
    private val rows: SyncTableRows,
    private val ids: IdGenerator,
    private val clock: Clock,
) {
    private val tables = rows.tables

    fun save(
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
            created_at = clock.now().toEpochMilliseconds(),
        )
    }

    /** Rows whose parent never arrived are taken out again and kept as conflicts, so the commit can succeed. */
    fun removeOrphans(): Int {
        var removed = 0
        repeat(MAX_ORPHAN_PASSES) {
            val orphans = tables.orphans().distinct()
            if (orphans.isEmpty()) return removed
            for ((table, rowid) in orphans) {
                val column = rows.keyColumns[table] ?: continue
                val id = tables.keyOfRowid(table, column, rowid) ?: continue
                val data = tables.readRow(table, column, id) ?: continue
                save(
                    table,
                    id,
                    ConflictSide.REMOTE,
                    ConflictReason.MISSING_PARENT,
                    rows.toSyncRow(table, data),
                    null,
                )
                tables.delete(table, column, id)
                removed++
            }
        }
        return removed
    }
}
