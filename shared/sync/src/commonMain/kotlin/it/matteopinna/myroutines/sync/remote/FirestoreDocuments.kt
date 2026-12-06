package it.matteopinna.myroutines.sync.remote

import it.matteopinna.myroutines.database.sync.RemoteChange
import it.matteopinna.myroutines.database.sync.SyncRow
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put

/** Rows as Firestore documents, and back. */
internal object FirestoreDocuments {
    const val API = "https://firestore.googleapis.com/v1"
    const val ROWS = "rows"
    const val DEVICES = "devices"
    const val REVOKED = "revoked"
    const val SYNCED_AT = "syncedAt"
    const val MAX_DEVICES = 50

    /** Firestore IDs cannot contain '/'; table names never contain '~'. */
    fun documentId(row: SyncRow): String = "${row.table}~${row.id.replace('/', '_')}"

    fun encode(row: SyncRow, deviceId: String, schema: Long): JsonObject =
        buildJsonObject {
            put("table", string(row.table))
            put("rowId", string(row.id))
            put("updatedAt", integer(row.updatedAt))
            put("version", integer(row.version))
            put("deleted", buildJsonObject { put("booleanValue", row.deleted) })
            put("device", string(deviceId))
            put("schema", integer(schema))
            put("row", string(row.row.toString()))
        }

    fun decode(document: JsonObject): RemoteChange? {
        val fields = document.fields()
        val table = fields.text("table") ?: return null
        val id = fields.text("rowId") ?: return null
        val data = fields.text("row")?.let { cloudJson.parseToJsonElement(it).jsonObject } ?: return null
        return RemoteChange(
            row =
                SyncRow(
                    table = table,
                    id = id,
                    updatedAt = fields.long("updatedAt"),
                    version = fields.long("version"),
                    deleted =
                        fields["deleted"]
                            ?.jsonObject
                            ?.get("booleanValue")
                            ?.jsonPrimitive
                            ?.content == "true",
                    row = data,
                ),
            deviceId = fields.text("device").orEmpty(),
        )
    }

    fun string(value: String): JsonObject = buildJsonObject { put("stringValue", value) }

    // Firestore sends 64-bit integers as strings.
    fun integer(value: Long?): JsonObject =
        buildJsonObject {
            if (value == null) put("nullValue", JsonNull) else put("integerValue", value.toString())
        }

    fun JsonObject.fields(): JsonObject = this["fields"]?.jsonObject ?: JsonObject(emptyMap())

    fun JsonObject.text(name: String): String? =
        this[name]
            ?.jsonObject
            ?.get(
                "stringValue",
            )?.jsonPrimitive
            ?.content

    fun JsonObject.long(name: String): Long? =
        this[name]
            ?.jsonObject
            ?.get("integerValue")
            ?.jsonPrimitive
            ?.content
            ?.toLongOrNull()
}
