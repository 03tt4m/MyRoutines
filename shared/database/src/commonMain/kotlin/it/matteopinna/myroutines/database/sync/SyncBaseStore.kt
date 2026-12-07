package it.matteopinna.myroutines.database.sync

import it.matteopinna.myroutines.database.MyRoutinesDatabase
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject

/** The last copy of each mergeable row the cloud is known to hold (ADR 0042). */
internal class SyncBaseStore(
    private val database: MyRoutinesDatabase,
) {
    fun read(table: String, id: String): JsonObject? =
        database.syncBaseQueries.select(table, id).executeAsOneOrNull()?.let {
            runCatching { Json.parseToJsonElement(it) as? JsonObject }.getOrNull()
        }

    fun save(row: SyncRow) {
        if (FieldMerge.applies(row.table)) database.syncBaseQueries.save(row.table, row.id, row.row.toString())
    }

    fun clear() = database.syncBaseQueries.deleteAll()
}
