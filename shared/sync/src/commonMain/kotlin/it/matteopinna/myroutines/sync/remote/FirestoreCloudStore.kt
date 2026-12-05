package it.matteopinna.myroutines.sync.remote

import io.ktor.client.HttpClient
import io.ktor.client.request.bearerAuth
import io.ktor.http.HttpMethod
import it.matteopinna.myroutines.database.sync.SyncRow
import it.matteopinna.myroutines.sync.config.SyncConfig
import it.matteopinna.myroutines.sync.remote.FirestoreDocuments.fields
import it.matteopinna.myroutines.sync.remote.FirestoreDocuments.long
import it.matteopinna.myroutines.sync.remote.FirestoreDocuments.text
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
                                put(
                                    "name",
                                    "$root/users/$uid/${FirestoreDocuments.ROWS}/${FirestoreDocuments.documentId(row)}",
                                )
                                put("fields", FirestoreDocuments.encode(row, deviceId, schema))
                            }
                            putJsonArray("updateTransforms") {
                                addJsonObject {
                                    put("fieldPath", FirestoreDocuments.SYNCED_AT)
                                    put("setToServerValue", "REQUEST_TIME")
                                }
                            }
                        }
                    }
                }
            }
        http.jsonCall(HttpMethod.Post, "$FirestoreDocuments.API/$root:commit", body.toString()) { bearerAuth(token) }
    }

    override suspend fun pull(uid: String, token: String, after: CloudCursor?, limit: Int): CloudPage {
        val query =
            buildJsonObject {
                putJsonObject("structuredQuery") {
                    putJsonArray("from") { addJsonObject { put("collectionId", FirestoreDocuments.ROWS) } }
                    putJsonArray("orderBy") {
                        addJsonObject {
                            putJsonObject("field") { put("fieldPath", FirestoreDocuments.SYNCED_AT) }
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
                "$FirestoreDocuments.API/$root/users/$uid:runQuery",
                query.toString(),
            ) { bearerAuth(token) }
        val documents = result.jsonArray.mapNotNull { it.jsonObject["document"]?.jsonObject }
        val changes = documents.mapNotNull(FirestoreDocuments::decode)
        val last = documents.lastOrNull()
        val next =
            last?.let {
                CloudCursor(
                    time =
                        it
                            .fields()[FirestoreDocuments.SYNCED_AT]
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
                            put("name", "$root/users/$uid/${FirestoreDocuments.DEVICES}/${device.id}")
                            putJsonObject("fields") {
                                put("name", FirestoreDocuments.string(device.name))
                                put("platform", FirestoreDocuments.string(device.platform))
                                put("lastSyncAt", FirestoreDocuments.integer(device.lastSyncAt))
                            }
                        }
                    }
                }
            }
        http.jsonCall(HttpMethod.Post, "$FirestoreDocuments.API/$root:commit", body.toString()) { bearerAuth(token) }
    }

    override suspend fun devices(uid: String, token: String): List<CloudDevice> {
        val result =
            http.jsonCall(
                HttpMethod.Get,
                "$FirestoreDocuments.API/$root/users/$uid/${FirestoreDocuments.DEVICES}?pageSize=${FirestoreDocuments.MAX_DEVICES}",
            ) {
                bearerAuth(token)
            }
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
            "$FirestoreDocuments.API/$root/users/$uid/${FirestoreDocuments.DEVICES}/$deviceId",
        ) { bearerAuth(token) }
    }
}
