package it.matteopinna.myroutines.database.sync

import it.matteopinna.myroutines.database.MyRoutinesDatabase
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import kotlinx.serialization.json.put

/**
 * A full download kept page by page on this device (E-A1-4). A pass cut short by the quota or the network goes on
 * from the last page saved instead of reading the whole cloud again; the merge waits until the last page.
 */
class StagedDownload internal constructor(
    private val database: MyRoutinesDatabase,
) {
    private val queries get() = database.syncDownloadQueries

    /** Where a full download of [accountId] at [schemaVersion] goes on, null at the start; another one is dropped. */
    fun begin(accountId: String, schemaVersion: Long): Pair<String, String>? =
        database.transactionWithResult {
            val saved = queries.select().executeAsOneOrNull()
            if (saved == null || saved.account_id != accountId || saved.schema_version != schemaVersion) {
                queries.clearPages()
                queries.start(accountId, schemaVersion)
                null
            } else {
                saved.cursor_time?.let { time -> saved.cursor_name?.let { time to it } }
            }
        }

    /** One page and where the next starts, together: a page is never counted twice. */
    fun savePage(changes: List<RemoteChange>, cursorTime: String?, cursorName: String?) {
        database.transaction {
            if (changes.isNotEmpty()) queries.addPage(encode(changes))
            if (cursorTime != null && cursorName != null) queries.saveCursor(cursorTime, cursorName)
        }
    }

    fun changes(): List<RemoteChange> = queries.selectPages().executeAsList().flatMap(::decode)

    fun clear() {
        database.transaction {
            queries.clearPages()
            queries.clear()
        }
    }

    private fun encode(changes: List<RemoteChange>): String =
        buildJsonArray {
            changes.forEach { change ->
                add(
                    buildJsonObject {
                        put("device", change.deviceId)
                        put("table", change.row.table)
                        put("id", change.row.id)
                        change.row.updatedAt?.let { put("updatedAt", it) }
                        change.row.version?.let { put("version", it) }
                        put("deleted", change.row.deleted)
                        put("row", change.row.row)
                    },
                )
            }
        }.toString()

    private fun decode(page: String): List<RemoteChange> =
        Json.parseToJsonElement(page).jsonArray.map { element ->
            val change = element.jsonObject

            fun text(name: String) = change.getValue(name).jsonPrimitive.content
            RemoteChange(
                SyncRow(
                    table = text("table"),
                    id = text("id"),
                    updatedAt = change["updatedAt"]?.jsonPrimitive?.longOrNull,
                    version = change["version"]?.jsonPrimitive?.longOrNull,
                    deleted = change["deleted"]?.jsonPrimitive?.booleanOrNull == true,
                    row = change.getValue("row") as JsonObject,
                ),
                text("device"),
            )
        }
}
