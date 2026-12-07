package it.matteopinna.myroutines.sync.remote

import io.ktor.client.HttpClient
import io.ktor.client.request.header
import io.ktor.client.request.prepareGet
import io.ktor.client.statement.bodyAsChannel
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.encodeURLParameter
import io.ktor.http.isSuccess
import io.ktor.utils.io.ByteReadChannel
import io.ktor.utils.io.readUTF8Line
import it.matteopinna.myroutines.sync.auth.SessionTokens
import it.matteopinna.myroutines.sync.config.SyncConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import kotlin.time.Clock

/**
 * Firebase Realtime Database is used only to fan out invalidations. Rows and conflict resolution stay in
 * Firestore, so a lost or duplicated signal cannot lose user data.
 */
class FirebaseRealtimeSyncSignal(
    private val http: HttpClient,
    private val config: SyncConfig,
    private val auth: SessionTokens,
    private val clock: Clock,
) : RealtimeSyncSignal {
    override val enabled: Boolean get() = config.realtimeDatabaseEnabled

    override fun observe(uid: String): Flow<String?> =
        flow {
            if (!enabled) return@flow
            var retryMs = INITIAL_RETRY_MS
            while (currentCoroutineContext().isActive) {
                try {
                    listen(uid) { emit(it) }
                    retryMs = INITIAL_RETRY_MS
                    delay(RECONNECT_DELAY_MS)
                } catch (error: CancellationException) {
                    throw error
                } catch (_: Exception) {
                    delay(retryMs)
                    retryMs = (retryMs * 2).coerceAtMost(MAX_RETRY_MS)
                }
            }
        }

    override suspend fun publish(uid: String, deviceId: String) {
        if (!enabled) return
        val token = auth.idToken()
        val body =
            buildJsonObject {
                put("device", deviceId)
                put("changedAt", clock.now().toEpochMilliseconds())
            }
        http.jsonCall(
            HttpMethod.Put,
            "${signalUrl(uid)}?auth=${token.encodeURLParameter()}",
            body.toString(),
            ContentType.Application.Json,
        )
    }

    override suspend fun revoke(uid: String, session: Long) {
        if (!enabled) return
        val url = "${userUrl(uid)}/revoked/$session.json?auth=${auth.idToken().encodeURLParameter()}"
        http.jsonCall(HttpMethod.Put, url, "true", ContentType.Application.Json)
    }

    private suspend fun listen(
        uid: String,
        onSignal: suspend (String?) -> Unit,
    ) {
        val token = auth.idToken()
        http
            .prepareGet("${signalUrl(uid)}?auth=${token.encodeURLParameter()}") {
                header(HttpHeaders.Accept, EVENT_STREAM)
            }.execute { response ->
                if (!response.status.isSuccess()) {
                    val detail = response.bodyAsText().take(MAX_ERROR_DETAIL)
                    throw when (response.status.value) {
                        HTTP_UNAUTHORIZED -> CloudException.SignedOut(detail)
                        HTTP_TOO_MANY -> CloudException.QuotaExceeded()
                        else -> CloudException.Server(response.status.value, detail)
                    }
                }
                // Firebase ID tokens expire after about an hour. Reconnect before expiry to obtain a fresh one.
                withTimeoutOrNull(STREAM_REFRESH_MS) {
                    consume(response.bodyAsChannel(), onSignal)
                }
            }
    }

    private suspend fun consume(
        channel: ByteReadChannel,
        onSignal: suspend (String?) -> Unit,
    ) {
        var event = ""
        val data = StringBuilder()
        while (true) {
            val line = channel.readUTF8Line() ?: break
            if (line.isEmpty()) {
                if (event == PUT_EVENT || event == PATCH_EVENT) onSignal(sender(data.toString()))
                event = ""
                data.clear()
            } else if (line.startsWith(EVENT_PREFIX)) {
                event = line.substringAfter(':').trim()
            } else if (line.startsWith(DATA_PREFIX)) {
                if (data.isNotEmpty()) data.append('\n')
                data.append(line.substringAfter(':').trimStart())
            }
        }
    }

    private fun sender(payload: String): String? =
        runCatching {
            cloudJson
                .parseToJsonElement(payload)
                .jsonObject["data"]
                ?.jsonObject
                ?.get("device")
                ?.jsonPrimitive
                ?.content
        }.getOrNull()

    private fun userUrl(uid: String): String =
        "${config.realtimeDatabaseUrl.trimEnd('/')}/users/${uid.encodeURLParameter()}"

    private fun signalUrl(uid: String): String = "${userUrl(uid)}/syncSignal.json"

    private companion object {
        const val EVENT_STREAM = "text/event-stream"
        const val EVENT_PREFIX = "event:"
        const val DATA_PREFIX = "data:"
        const val PUT_EVENT = "put"
        const val PATCH_EVENT = "patch"
        const val HTTP_UNAUTHORIZED = 401
        const val HTTP_TOO_MANY = 429
        const val MAX_ERROR_DETAIL = 200
        const val INITIAL_RETRY_MS = 1_000L
        const val MAX_RETRY_MS = 5 * 60 * 1_000L
        const val RECONNECT_DELAY_MS = 1_000L
        const val STREAM_REFRESH_MS = 55 * 60 * 1_000L
    }
}
