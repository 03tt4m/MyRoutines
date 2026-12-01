package it.matteopinna.myroutines.database.trash

import it.matteopinna.myroutines.database.MyRoutinesDatabase
import it.matteopinna.myroutines.database.backup.ForeignKey
import it.matteopinna.myroutines.database.backup.SqliteTables
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

/**
 * Deletes rows for good, with what depends on them, following the declared foreign keys (ADR 0014):
 * a NOT NULL child goes too; a nullable child goes if it is in the Trash as well, otherwise it only loses
 * the link (so the Activity Ledger keeps its entries). Each deleted row leaves a `purged_row` marker.
 * Call it inside a transaction.
 */
internal class Purger(
    private val database: MyRoutinesDatabase,
    private val tables: SqliteTables,
) {
    /** Parent table to the foreign keys pointing at it. */
    private val children: Map<String, List<ForeignKey>> by lazy {
        tables.dataTables().flatMap(tables::foreignKeys).groupBy { it.parent }
    }

    private val keys = mutableMapOf<String, String?>()
    private val parents = mutableMapOf<String, List<ForeignKey>>()

    /** Deletes [table]/[id] and its dependants; returns every synced row removed, as "table/id". */
    fun purge(table: String, id: String, purgedAt: Long): List<String> {
        val removed = mutableListOf<String>()
        remove(table, id, removed)
        removed.forEach { marker ->
            val (entity, entityId) = split(marker)
            database.purgedRowQueries.insert(marker, entity, entityId, purgedAt, purgedAt)
            database.syncOutboxQueries.deleteForEntity(entity, entityId)
        }
        return removed
    }

    fun isPurged(table: String, id: String): Boolean =
        database.purgedRowQueries.exists(marker(table, id)).executeAsOne()

    /**
     * A downloaded row cleaned of links to purged rows: optional ones are emptied; a required one means the
     * row belongs to something deleted for good and must not come back (null).
     */
    fun detach(table: String, row: JsonObject): JsonObject? {
        var result = row
        for (key in parents.getOrPut(table) { tables.foreignKeys(table) }) {
            val value = (row[key.column] as? JsonPrimitive)?.takeIf { it !is JsonNull }?.content ?: continue
            if (!isPurged(key.parent, value)) continue
            if (key.required) return null
            result = JsonObject(result + (key.column to JsonNull))
        }
        return result
    }

    private fun remove(table: String, id: String, removed: MutableList<String>) {
        val key = keyOf(table) ?: return
        if (tables.readRow(table, key, id) == null) return
        removed += marker(table, id)
        for (link in children[table].orEmpty()) {
            val childKey = keyOf(link.child)
            if (childKey == null) {
                if (link.required) {
                    tables.deleteWhere(link.child, link.column, id)
                } else {
                    tables.clearWhere(link.child, link.column, id)
                }
                continue
            }
            for (childId in tables.keysWhere(link.child, childKey, link.column, id)) {
                if (link.child == table && childId == id) continue
                val child = tables.readRow(link.child, childKey, childId) ?: continue
                val inTrash = child[DELETED_AT]?.let { it !is JsonNull } == true
                if (link.required || inTrash) remove(link.child, childId, removed)
            }
            if (!link.required) tables.clearWhere(link.child, link.column, id)
        }
        tables.delete(table, key, id)
    }

    /** The single text primary key of [table], or null when it has none (such rows are not synced). */
    private fun keyOf(table: String): String? =
        keys.getOrPut(table) { tables.primaryKey(table)?.takeIf { tables.columns(table)[it] == "TEXT" } }

    companion object {
        const val MARKERS = "purged_row"
        private const val DELETED_AT = "deleted_at"

        fun marker(table: String, id: String): String = "$table/$id"

        fun split(marker: String): Pair<String, String> = marker.substringBefore('/') to marker.substringAfter('/')
    }
}
