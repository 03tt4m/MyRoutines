package it.matteopinna.myroutines.sync.calendar

import io.ktor.client.HttpClient
import io.ktor.http.ContentType
import io.ktor.http.HttpMethod
import io.ktor.http.encodeURLParameter
import it.matteopinna.myroutines.core.i18n.AppLanguage
import it.matteopinna.myroutines.sync.auth.LoopbackAuthorization
import it.matteopinna.myroutines.sync.auth.ScopesNotGranted
import it.matteopinna.myroutines.sync.auth.SessionStore
import it.matteopinna.myroutines.sync.auth.SignInFailed
import it.matteopinna.myroutines.sync.auth.StoredSession
import it.matteopinna.myroutines.sync.config.SyncConfig
import it.matteopinna.myroutines.sync.drive.DRIVE_SCOPES
import it.matteopinna.myroutines.sync.drive.DriveConsent
import it.matteopinna.myroutines.sync.drive.DriveTokens
import it.matteopinna.myroutines.sync.remote.CloudException
import it.matteopinna.myroutines.sync.remote.jsonCall
import it.matteopinna.myroutines.sync.tasks.TASKS_SCOPES
import it.matteopinna.myroutines.sync.tasks.TasksConsent
import it.matteopinna.myroutines.sync.tasks.TasksTokens
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlin.time.Clock

/**
 * Google access on Windows for one set of [scopes] (Calendar, ADR 0008; Drive, ADR 0015; Tasks, ADR 0016): the loopback flow
 * with offline access gives a refresh token, kept in a DPAPI file ([store]); access tokens are refreshed from
 * it and live in memory only. One instance per scope set, each with its own file.
 */
internal open class DesktopGoogleTokens(
    private val http: HttpClient,
    private val config: SyncConfig,
    private val store: SessionStore,
    private val clock: Clock,
    private val scopes: List<String> = CALENDAR_SCOPES,
) : CalendarTokens,
    CalendarConsent,
    DriveTokens,
    DriveConsent,
    TasksTokens,
    TasksConsent {
    private val mutex = Mutex()
    private var cached: Pair<String, Long>? = null

    override val available: Boolean get() = config.desktopClientId.isNotBlank()

    override suspend fun grant() {
        val result =
            LoopbackAuthorization(http, config).authorize(
                scopes.joinToString(" "),
                listOf("access_type" to "offline", "prompt" to "consent select_account"),
            )
        val granted = result.field("scope").orEmpty().split(' ')
        if (!granted.containsAll(scopes)) throw ScopesNotGranted()
        val refresh =
            result.field("refresh_token")
                ?: throw SignInFailed(
                    AppLanguage.current().pick(
                        "Google non ha restituito l'accesso",
                        "Google did not return access",
                        "Google no ha devuelto el acceso",
                    ),
                )
        mutex.withLock {
            store.save(StoredSession(uid = "", email = "", refreshToken = refresh))
            cache(result)
        }
    }

    override suspend fun accessToken(): String =
        mutex.withLock {
            cached?.takeIf { it.second > now() + MARGIN_MS }?.let { return it.first }
            val session = store.load() ?: throw CloudException.SignedOut("Google access not granted")
            val form =
                listOf(
                    "client_id" to config.desktopClientId,
                    "client_secret" to config.desktopClientSecret,
                    "refresh_token" to session.refreshToken,
                    "grant_type" to "refresh_token",
                ).joinToString("&") { (name, value) -> "$name=${value.encodeURLParameter()}" }
            val result =
                try {
                    http.jsonCall(
                        HttpMethod.Post,
                        LoopbackAuthorization.TOKEN_URL,
                        form,
                        ContentType.Application.FormUrlEncoded,
                    )
                } catch (error: CloudException.Server) {
                    // invalid_grant: revoked, expired (Testing mode lasts 7 days) or password changed.
                    if (error.status == HTTP_BAD_REQUEST) throw CloudException.SignedOut("Google access revoked")
                    throw error
                }
            cache(result)
        }

    override suspend fun invalidate(token: String) {
        mutex.withLock { if (cached?.first == token) cached = null }
    }

    override suspend fun revoke() {
        val session = mutex.withLock { store.load().also { store.clear() }.also { cached = null } } ?: return
        http.jsonCall(
            HttpMethod.Post,
            REVOKE_URL,
            "token=${session.refreshToken.encodeURLParameter()}",
            ContentType.Application.FormUrlEncoded,
        )
    }

    private fun cache(result: JsonElement): String {
        val token = result.field("access_token") ?: throw CloudException.Server(HTTP_OK, "Missing access_token")
        val seconds = result.field("expires_in")?.toLongOrNull() ?: DEFAULT_LIFETIME_S
        cached = token to now() + seconds * MILLIS
        return token
    }

    private fun JsonElement.field(name: String): String? = jsonObject[name]?.jsonPrimitive?.content

    private fun now(): Long = clock.now().toEpochMilliseconds()

    private companion object {
        const val REVOKE_URL = "https://oauth2.googleapis.com/revoke"
        const val HTTP_OK = 200
        const val HTTP_BAD_REQUEST = 400
        const val MARGIN_MS = 5 * 60 * 1000L
        const val DEFAULT_LIFETIME_S = 3600L
        const val MILLIS = 1000L
    }
}

/** Drive access (ADR 0015): its own grant and refresh token, apart from Calendar's. */
internal class DesktopDriveTokens(
    http: HttpClient,
    config: SyncConfig,
    store: SessionStore,
    clock: Clock,
) : DesktopGoogleTokens(http, config, store, clock, DRIVE_SCOPES)

/** Google Tasks access (ADR 0016): its own grant and refresh token too. */
internal class DesktopTasksTokens(
    http: HttpClient,
    config: SyncConfig,
    store: SessionStore,
    clock: Clock,
) : DesktopGoogleTokens(http, config, store, clock, TASKS_SCOPES)
