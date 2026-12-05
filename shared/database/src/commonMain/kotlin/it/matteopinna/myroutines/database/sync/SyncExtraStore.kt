package it.matteopinna.myroutines.database.sync

import app.cash.sqldelight.db.SqlDriver
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import it.matteopinna.myroutines.database.Sync_extra
import it.matteopinna.myroutines.database.backup.queryRows
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

/**
 * Columns a newer version of the app put in synced rows (ADR 0021). Whoever wins a merge, the last value seen in
 * the cloud is remembered, sent back with the row, and written into it once an update knows the column.
 */
class SyncExtraStore internal constructor(
    private val database: MyRoutinesDatabase,
    private val driver: SqlDriver,
    private val rows: SyncTableRows,
) {
    private val tables = rows.tables
    private val queries get() = database.syncExtraQueries

    /** Remembers the columns of a downloaded row that this schema does not have. */
    internal fun keep(remote: SyncRow) {
        val known = tables.columns(remote.table)
        val unknown = remote.row.filterKeys { it !in known }
        if (unknown.isEmpty()) return
        val merged = JsonObject(stored(remote.table, remote.id) + unknown)
        queries.save(remote.table, remote.id, merged.toString())
    }

    /** The row as it must be uploaded: with the columns remembered for it. */
    internal fun complete(row: SyncRow): SyncRow {
        val extra = stored(row.table, row.id)
        return if (extra.isEmpty()) row else row.copy(row = JsonObject(extra + row.row))
    }

    /**
     * Writes the remembered columns that an update of the app has added into their rows, without a new date or
     * version: it is the same revision. A column the user already changed keeps the user's value.
     */
    fun adopt() {
        val written = mutableSetOf<String>()
        database.transaction {
            queries.selectAll().executeAsList().forEach { entry -> if (adopt(entry)) written += entry.entity_type }
        }
        if (written.isNotEmpty()) driver.notifyListeners(*written.toTypedArray())
    }

    private fun adopt(entry: Sync_extra): Boolean {
        val table = entry.entity_type
        if (table !in rows.syncedTables()) return false
        val extra = parse(entry.columns)
        val defaults = defaults(table)
        val added = extra.filterKeys { it in defaults }
        if (added.isEmpty()) return false
        val local = tables.readRow(table, rows.key(table), entry.entity_id)
        val untouched =
            if (local == null) {
                emptyMap()
            } else {
                added.filterKeys { isDefault(local[it], defaults[it]) }.mapValues { it.value.jsonPrimitive }
            }
        if (local != null && untouched.isNotEmpty() && !write(table, local + untouched)) return false
        forget(table, entry.entity_id, JsonObject(extra - added.keys))
        return untouched.isNotEmpty()
    }

    /** Column name to the default declared for it, as written in the schema; null when it has none. */
    private fun defaults(table: String): Map<String, String?> =
        driver
            .queryRows("SELECT name, dflt_value FROM pragma_table_info(?)", 1, { bindString(0, table) }) {
                it.getString(0)!! to it.getString(1)
            }.toMap()

    private fun forget(table: String, id: String, rest: JsonObject) {
        if (rest.isEmpty()) queries.delete(table, id) else queries.save(table, id, rest.toString())
    }

    /** False when the value cannot enter yet (a parent still to be downloaded): it stays remembered. */
    private fun write(table: String, row: Map<String, JsonPrimitive>): Boolean =
        try {
            tables.upsert(table, rows.key(table), row)
            true
        } catch (
            @Suppress("TooGenericExceptionCaught") error: Exception,
        ) {
            if (!isConstraint(error)) throw error
            false
        }

    private fun isDefault(value: JsonPrimitive?, default: String?): Boolean =
        value == null || value is JsonNull || value.content == default?.removeSurrounding("'")

    private fun stored(table: String, id: String): JsonObject =
        queries.select(table, id).executeAsOneOrNull()?.let(::parse) ?: JsonObject(emptyMap())

    private fun parse(columns: String): JsonObject = Json.parseToJsonElement(columns).jsonObject
}
