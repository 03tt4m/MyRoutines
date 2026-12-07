package it.matteopinna.myroutines.database.backup

import it.matteopinna.myroutines.database.MyRoutinesDatabase
import it.matteopinna.myroutines.database.sync.SyncTableRows
import it.matteopinna.myroutines.database.sync.UPDATED_AT
import it.matteopinna.myroutines.database.sync.VERSION
import it.matteopinna.myroutines.database.sync.isConstraint
import it.matteopinna.myroutines.database.sync.long
import it.matteopinna.myroutines.database.trash.Purger
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonPrimitive

private data class RowKey(
    val table: String,
    val id: String,
)

/** The synced rows of a backup, found by table and id. */
internal class BackupRows(
    tables: List<TableData>,
    rows: SyncTableRows,
) {
    private val byTable: Map<String, Map<String, Map<String, JsonPrimitive>>> =
        tables.filter { it.name in rows.syncedTables() }.associate { table ->
            val key = rows.key(table.name)
            table.name to
                table.rows
                    .map { table.columns.zip(it).toMap() }
                    .associateBy { it.getValue(key).content }
        }

    fun ids(table: String): Collection<String> = byTable[table]?.keys.orEmpty()

    fun row(table: String, id: String): Map<String, JsonPrimitive>? = byTable[table]?.get(id)
}

/** Writes the chosen rows of a backup over the current data, with the parents they need. */
internal class RowRecovery(
    database: MyRoutinesDatabase,
    private val rows: SyncTableRows,
    private val backup: BackupRows,
) {
    private val tables = rows.tables
    private val purger = Purger(database, tables)
    private val seen = mutableSetOf<RowKey>()
    private val queue = ArrayDeque<RowKey>()

    var changed = 0
        private set
    val touched = mutableSetOf<String>()

    fun recover(chosen: Set<String>) {
        chosen.forEach { table -> backup.ids(table).forEach { queue.add(RowKey(table, it)) } }
        while (queue.isNotEmpty()) {
            val next = queue.removeFirst()
            if (seen.add(next)) recover(next)
        }
    }

    private fun recover(key: RowKey) {
        val saved = backup.row(key.table, key.id) ?: return
        if (!rows.isShared(key.table, key.id) || purger.isPurged(key.table, key.id)) return
        val clean = purger.detach(key.table, JsonObject(saved)) ?: return
        val row = clean.mapValues { it.value.jsonPrimitive }
        queueMissingParents(key.table, row)
        write(key, row)
    }

    private fun queueMissingParents(table: String, row: Map<String, JsonPrimitive>) {
        tables.relations
            .foreignKeys(table)
            .filter { it.parent in rows.syncedTables() }
            .forEach { link ->
                val parent = row[link.column]?.contentOrNull
                if (parent != null && tables.readRow(link.parent, rows.key(link.parent), parent) == null) {
                    queue.add(RowKey(link.parent, parent))
                }
            }
    }

    private fun write(key: RowKey, saved: Map<String, JsonPrimitive>) {
        val current = tables.readRow(key.table, rows.key(key.table), key.id)
        // Rows without updated_at are append-only history: the one already here stays.
        if (current != null && (UPDATED_AT !in current || sameContent(current, saved))) return
        val restored = saved.toMutableMap()
        if (UPDATED_AT in restored) restored[UPDATED_AT] = JsonPrimitive(rows.now())
        if (VERSION in restored) {
            restored[VERSION] = JsonPrimitive(maxOf(current?.long(VERSION) ?: 0, saved.long(VERSION) ?: 0) + 1)
        }
        try {
            tables.upsert(key.table, rows.key(key.table), restored)
        } catch (
            @Suppress("TooGenericExceptionCaught") error: Exception,
        ) {
            // A name already taken by a newer item (for example a tag): the current one stays.
            if (!isConstraint(error)) throw error
            return
        }
        rows.record(rows.toSyncRow(key.table, restored))
        touched += key.table
        changed++
    }

    private fun sameContent(current: Map<String, JsonPrimitive>, saved: Map<String, JsonPrimitive>): Boolean =
        saved.all { (column, value) -> column == UPDATED_AT || column == VERSION || current[column] == value }
}
