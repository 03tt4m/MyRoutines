package it.matteopinna.myroutines.sync.remote

import io.ktor.client.HttpClient
import io.ktor.client.request.bearerAuth
import io.ktor.http.HttpMethod
import it.matteopinna.myroutines.database.sync.RemoteChange
import it.matteopinna.myroutines.database.sync.SyncRow
import it.matteopinna.myroutines.sync.config.SyncConfig
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.addJsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject

/**
 * Firestore through REST. Layout: `users/{uid}/rows/{table}~{id}` holds the latest snapshot of each row,
 * `users/{uid}/devices/{deviceId}` the device list. `syncedAt` is set by the server at commit, so the
 * download can follow it in order without missing rows written by other devices.
 */
class FirestoreCloudStore(
    private val http: HttpClient,
    private val config: SyncConfig,
) : CloudStore {
    private val root get() = "projects/${config.projectId}/databases/(default)/documents"

    override suspend fun push(uid: String, token: String, deviceId: String, schema: Long, rows: List<SyncRow>) {
        if (rows.isEmpty()) return
        val body =
            buildJsonObject {
                putJsonArray("writes") {
                    rows.forEach { row ->
                        addJsonObject {
                            putJsonObject("update") {
                                put("name", "$root/users/$uid/$ROWS/${documentId(row)}")
                                put("fields", encode(row, deviceId, schema))
                            }
                            putJsonArray("updateTransforms") {
                                addJsonObject {
                                    put("fieldPath", SYNCED_AT)
                                    put("setToServerValue", "REQUEST_TIME")
                                }
                            }
                        }
                    }
                }
            }
        http.jsonCall(HttpMethod.Post, "$API/$root:commit", body.toString()) { bearerAuth(token) }
    }

    override suspend fun pull(uid: String, token: String, after: CloudCursor?, limit: Int): CloudPage {
        val query =
            buildJsonObject {
                putJsonObject("structuredQuery") {
                    putJsonArray("from") { addJsonObject { put("collectionId", ROWS) } }
                    putJsonArray("orderBy") {
                        addJsonObject {
                            putJsonObject("field") { put("fieldPath", SYNCED_AT) }
                            put("direction", "ASCENDING")
                        }
                        addJsonObject {
                            putJsonObject("field") { put("fieldPath", "__name__") }
                            put("direction", "ASCENDING")
                        }
                    }
                    if (after != null) {
                        putJsonObject("startAt") {
                            putJsonArray("values") {
                                addJsonObject { put("timestampValue", after.time) }
                                addJsonObject { put("referenceValue", after.name) }
                            }
                            put("before", false)
                        }
                    }
                    put("limit", limit)
                }
            }
        val result =
            http.jsonCall(
                HttpMethod.Post,
                "$API/$root/users/$uid:runQuery",
                query.toString(),
            ) { bearerAuth(token) }
        val documents = result.jsonArray.mapNotNull { it.jsonObject["document"]?.jsonObject }
        val changes = documents.mapNotNull(::decode)
        val last = documents.lastOrNull()
        val next =
            last?.let {
                CloudCursor(
                    time =
                        it
                            .fields()[SYNCED_AT]
                            ?.jsonObject
                            ?.get("timestampValue")
                            ?.jsonPrimitive
                            ?.content
                            .orEmpty(),
                    name = it.getValue("name").jsonPrimitive.content,
                )
            }
        return CloudPage(changes, next)
    }

    override suspend fun registerDevice(uid: String, token: String, device: CloudDevice) {
        val body =
            buildJsonObject {
                putJsonArray("writes") {
                    addJsonObject {
                        putJsonObject("update") {
                            put("name", "$root/users/$uid/$DEVICES/${device.id}")
                            putJsonObject("fields") {
                                put("name", string(device.name))
                                put("platform", string(device.platform))
                                put("lastSyncAt", integer(device.lastSyncAt))
                            }
                        }
                    }
                }
            }
        http.jsonCall(HttpMethod.Post, "$API/$root:commit", body.toString()) { bearerAuth(token) }
    }

    override suspend fun devices(uid: String, token: String): List<CloudDevice> {
        val result =
            http.jsonCall(HttpMethod.Get, "$API/$root/users/$uid/$DEVICES?pageSize=$MAX_DEVICES") { bearerAuth(token) }
        val documents = result.jsonObject["documents"]?.jsonArray ?: return emptyList()
        return documents.map { element ->
            val document = element.jsonObject
            val fields = document.fields()
            CloudDevice(
                id =
                    document
                        .getValue("name")
                        .jsonPrimitive.content
                        .substringAfterLast('/'),
                name = fields.text("name").orEmpty(),
                platform = fields.text("platform").orEmpty(),
                lastSyncAt = fields.long("lastSyncAt"),
            )
        }
    }

    override suspend fun removeDevice(uid: String, token: String, deviceId: String) {
        http.jsonCall(
            HttpMethod.Delete,
            "$API/$root/users/$uid/$DEVICES/$deviceId",
        ) { bearerAuth(token) }
    }

    internal companion object {
        const val API = "https://firestore.googleapis.com/v1"
        const val ROWS = "rows"
        const val DEVICES = "devices"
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

        private fun string(value: String): JsonObject = buildJsonObject { put("stringValue", value) }

        // Firestore sends 64-bit integers as strings.
        private fun integer(value: Long?): JsonObject =
            buildJsonObject {
                if (value == null) put("nullValue", JsonNull) else put("integerValue", value.toString())
            }

        private fun JsonObject.fields(): JsonObject = this["fields"]?.jsonObject ?: JsonObject(emptyMap())

        private fun JsonObject.text(name: String): String? =
            this[name]
                ?.jsonObject
                ?.get(
                    "stringValue",
                )?.jsonPrimitive
                ?.content

        private fun JsonObject.long(name: String): Long? =
            this[name]
                ?.jsonObject
                ?.get("integerValue")
                ?.jsonPrimitive
                ?.content
                ?.toLongOrNull()
    }
}
