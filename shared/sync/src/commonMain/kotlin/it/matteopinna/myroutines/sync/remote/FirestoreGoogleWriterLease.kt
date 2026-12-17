package it.matteopinna.myroutines.sync.remote

import io.ktor.client.HttpClient
import io.ktor.client.request.bearerAuth
import io.ktor.http.HttpMethod
import it.matteopinna.myroutines.sync.remote.FirestoreDocuments.fields
import it.matteopinna.myroutines.sync.remote.FirestoreDocuments.long
import it.matteopinna.myroutines.sync.remote.FirestoreDocuments.text
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.addJsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject

/** A Firestore document claimed with a conditional write, so only one device wins a service at a time. */
internal class FirestoreGoogleWriterLease(
    private val http: HttpClient,
    projectId: String,
) {
    private val root = "projects/$projectId/databases/(default)/documents"

    suspend fun acquire(
        uid: String,
        token: String,
        service: String,
        deviceId: String,
        now: Long,
        expiresAt: Long,
    ): Boolean {
        val name = documentName(uid, service)
        val document =
            try {
                deniedAsRevoked {
                    http.jsonCall(HttpMethod.Get, "${FirestoreDocuments.API}/$name") { bearerAuth(token) }.jsonObject
                }
            } catch (error: CloudException.Server) {
                if (error.status == HTTP_NOT_FOUND) return write(name, token, deviceId, expiresAt, exists = false)
                throw error
            }
        val fields = document.fields()
        val owner = fields.text(OWNER).orEmpty()
        val expiry = fields.long(EXPIRES_AT) ?: 0L
        if (owner != deviceId && expiry > now) return false
        val updateTime = document[UPDATE_TIME]?.let { (it as? JsonPrimitive)?.content } ?: return false
        return write(name, token, deviceId, expiresAt, updateTime = updateTime)
    }

    suspend fun release(uid: String, token: String, service: String, deviceId: String) {
        val name = documentName(uid, service)
        val document =
            try {
                deniedAsRevoked {
                    http.jsonCall(HttpMethod.Get, "${FirestoreDocuments.API}/$name") { bearerAuth(token) }.jsonObject
                }
            } catch (error: CloudException.Server) {
                if (error.status == HTTP_NOT_FOUND) return
                throw error
            }
        if (document.fields().text(OWNER) != deviceId) return
        val updateTime = (document[UPDATE_TIME] as? kotlinx.serialization.json.JsonPrimitive)?.content ?: return
        val body =
            buildJsonObject {
                putJsonArray("writes") {
                    addJsonObject {
                        put("delete", name)
                        putJsonObject("currentDocument") { put("updateTime", updateTime) }
                    }
                }
            }
        try {
            commit(token, body)
        } catch (error: CloudException.Server) {
            if (!error.isPreconditionFailure()) throw error
        }
    }

    private suspend fun write(
        name: String,
        token: String,
        deviceId: String,
        expiresAt: Long,
        exists: Boolean? = null,
        updateTime: String? = null,
    ): Boolean {
        val body =
            buildJsonObject {
                putJsonArray("writes") {
                    addJsonObject {
                        putJsonObject("update") {
                            put("name", name)
                            putJsonObject("fields") {
                                put(OWNER, FirestoreDocuments.string(deviceId))
                                put(EXPIRES_AT, FirestoreDocuments.integer(expiresAt))
                            }
                        }
                        putJsonObject("currentDocument") {
                            when {
                                updateTime != null -> put("updateTime", updateTime)
                                exists != null -> put("exists", exists)
                            }
                        }
                    }
                }
            }
        return try {
            commit(token, body)
            true
        } catch (error: CloudException.Server) {
            if (error.isPreconditionFailure()) false else throw error
        }
    }

    private suspend fun commit(token: String, body: JsonObject) {
        deniedAsRevoked {
            http.jsonCall(HttpMethod.Post, "${FirestoreDocuments.API}/$root:commit", body.toString()) {
                bearerAuth(token)
            }
        }
    }

    private fun documentName(uid: String, service: String): String = "$root/users/$uid/googleWriters/$service"

    // ALREADY_EXISTS: another device created the document first, the same lost race as a changed one.
    private fun CloudException.Server.isPreconditionFailure(): Boolean =
        (status == HTTP_CONFLICT || status == HTTP_BAD_REQUEST) &&
            LOST_RACE.any { it in message.orEmpty() }

    private companion object {
        const val OWNER = "deviceId"
        const val EXPIRES_AT = "expiresAt"
        const val UPDATE_TIME = "updateTime"
        const val HTTP_NOT_FOUND = 404
        const val HTTP_CONFLICT = 409
        const val HTTP_BAD_REQUEST = 400
        val LOST_RACE = listOf("FAILED_PRECONDITION", "precondition", "ALREADY_EXISTS")
    }
}
