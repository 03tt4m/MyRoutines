package it.matteopinna.myroutines.sync.remote

import io.ktor.client.HttpClient
import io.ktor.client.request.bearerAuth
import io.ktor.http.HttpMethod
import it.matteopinna.myroutines.sync.config.SyncConfig
import it.matteopinna.myroutines.sync.remote.FirestoreDocuments.fields
import it.matteopinna.myroutines.sync.remote.FirestoreDocuments.long
import it.matteopinna.myroutines.sync.remote.FirestoreDocuments.text
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonObject

/** The device list and the revoked sessions of one account: `users/{uid}/devices` and `users/{uid}/revoked`. */
internal class FirestoreDeviceDirectory(
    private val http: HttpClient,
    private val config: SyncConfig,
) {
    private val root get() = "projects/${config.projectId}/databases/(default)/documents"

    suspend fun register(uid: String, token: String, device: CloudDevice) {
        commit(token, listOf(entry(uid, device)))
    }

    suspend fun list(uid: String, token: String): List<CloudDevice> {
        val result =
            deniedAsRevoked {
                http.jsonCall(
                    HttpMethod.Get,
                    "${FirestoreDocuments.API}/$root/users/$uid/${FirestoreDocuments.DEVICES}" +
                        "?pageSize=${FirestoreDocuments.MAX_DEVICES}",
                ) { bearerAuth(token) }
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
                session = fields.long("session"),
            )
        }
    }

    suspend fun remove(uid: String, token: String, deviceId: String) {
        deniedAsRevoked {
            http.jsonCall(
                HttpMethod.Delete,
                "${FirestoreDocuments.API}/$root/users/$uid/${FirestoreDocuments.DEVICES}/$deviceId",
            ) { bearerAuth(token) }
        }
    }

    /** One commit: the session enters the revoked list and the device leaves the directory, or neither happens. */
    suspend fun revoke(uid: String, token: String, device: CloudDevice, session: Long, at: Long) {
        val revoked =
            buildJsonObject {
                putJsonObject("update") {
                    put("name", "$root/users/$uid/${FirestoreDocuments.REVOKED}/$session")
                    putJsonObject("fields") {
                        put("deviceId", FirestoreDocuments.string(device.id))
                        put("name", FirestoreDocuments.string(device.name))
                        put("revokedAt", FirestoreDocuments.integer(at))
                    }
                }
            }
        val removed =
            buildJsonObject { put("delete", "$root/users/$uid/${FirestoreDocuments.DEVICES}/${device.id}") }
        commit(token, listOf(revoked, removed))
    }

    private fun entry(uid: String, device: CloudDevice) =
        buildJsonObject {
            putJsonObject("update") {
                put("name", "$root/users/$uid/${FirestoreDocuments.DEVICES}/${device.id}")
                putJsonObject("fields") {
                    put("name", FirestoreDocuments.string(device.name))
                    put("platform", FirestoreDocuments.string(device.platform))
                    put("lastSyncAt", FirestoreDocuments.integer(device.lastSyncAt))
                    if (device.session != null) put("session", FirestoreDocuments.integer(device.session))
                }
            }
        }

    private suspend fun commit(token: String, writes: List<JsonObject>) {
        val body = buildJsonObject { put("writes", JsonArray(writes)) }
        deniedAsRevoked {
            http.jsonCall(HttpMethod.Post, "${FirestoreDocuments.API}/$root:commit", body.toString()) {
                bearerAuth(token)
            }
        }
    }
}
