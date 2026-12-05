package it.matteopinna.myroutines.sync.auth

import io.ktor.client.HttpClient
import io.ktor.http.ContentType
import io.ktor.http.HttpMethod
import io.ktor.http.encodeURLParameter
import it.matteopinna.myroutines.sync.config.SyncConfig
import it.matteopinna.myroutines.sync.remote.CloudException
import it.matteopinna.myroutines.sync.remote.jsonCall
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import kotlin.time.Clock

private const val HTTP_OK = 200

/**
 * Firebase Authentication through its REST API (no Firebase SDK, ADR 0007): a Google ID token becomes a
 * Firebase session; the short-lived ID token is refreshed from the stored refresh token when needed.
 */
class FirebaseAuth(
    private val http: HttpClient,
    private val config: SyncConfig,
    private val store: SessionStore,
    private val clock: Clock,
) : SessionTokens {
    private val mutex = Mutex()
    private var cached: CachedToken? = null
    private val _account = MutableStateFlow(store.load()?.let { Account(it.uid, it.email) })

    override val account: StateFlow<Account?> = _account.asStateFlow()

    @Suppress("ThrowsCount") // Each failure of the provider becomes its own error.
    suspend fun signIn(googleIdToken: String): Account {
        if (config.webClientId.isBlank()) {
            throw CloudException.Server(
                HTTP_OK,
                "Questa build non ha la sincronizzazione cloud configurata (Web client ID mancante). " +
                    "Installa l'APK firmato della release o compila con MYROUTINES_GOOGLE_WEB_CLIENT_ID impostato.",
            )
        }
        val body =
            buildJsonObject {
                put("postBody", "id_token=${googleIdToken.encodeURLParameter()}&providerId=google.com")
                put("requestUri", "http://localhost")
                put("returnSecureToken", true)
                put("returnIdpCredential", true)
            }
        val result =
            http.jsonCall(
                HttpMethod.Post,
                "$IDENTITY/accounts:signInWithIdp?key=${config.apiKey}",
                body.toString(),
            )
        val uid =
            result.stringOrNull("localId")
                ?: if (result.booleanOrNull("needConfirmation") == true) {
                    throw CloudException.Server(
                        HTTP_OK,
                        "L'account Google esiste già in Firebase con un altro metodo di accesso. " +
                            "Accedi con quel metodo e collega Google al profilo esistente.",
                    )
                } else {
                    val reason = result.stringOrNull("errorMessage")?.takeIf { it.isNotBlank() }
                    if (reason == "ADMIN_ONLY_OPERATION") {
                        throw CloudException.Server(
                            HTTP_OK,
                            "In Firebase la creazione di nuovi account è disattivata e questo account Google " +
                                "non esiste ancora. Crea l'account in Authentication > Users (stessa email) " +
                                "oppure abilita temporaneamente le nuove registrazioni in Authentication > Settings.",
                        )
                    }
                    val fields =
                        result.jsonObject.keys
                            .sorted()
                            .joinToString()
                    throw CloudException.Server(
                        HTTP_OK,
                        buildString {
                            append("Firebase ha risposto senza localId")
                            reason?.let { append(" (motivo: $it)") }
                            append(". Campi: $fields. ")
                            append("Controlla che il Web client ID configurato in Firebase coincida con ")
                            append("MYROUTINES_GOOGLE_WEB_CLIENT_ID e che Google sia abilitato come provider.")
                        },
                    )
                }
        val email = result.stringOrNull("email").orEmpty()
        val session = StoredSession(uid, email, result.string("refreshToken"))
        mutex.withLock {
            store.save(session)
            cached = CachedToken(result.string("idToken"), expiry(result.string("expiresIn")))
        }
        return Account(uid, email).also { _account.value = it }
    }

    /** A valid ID token for Firestore; [CloudException.SignedOut] if the session ended on the server. */
    override suspend fun idToken(): String =
        mutex.withLock {
            cached?.takeIf { it.expiresAt > now() + REFRESH_MARGIN_MS }?.let { return it.token }
            val session = store.load() ?: throw CloudException.SignedOut("No session")
            val result =
                try {
                    http.jsonCall(
                        HttpMethod.Post,
                        "$SECURE_TOKEN/token?key=${config.apiKey}",
                        "grant_type=refresh_token&refresh_token=${session.refreshToken.encodeURLParameter()}",
                        ContentType.Application.FormUrlEncoded,
                    )
                } catch (error: CloudException.SignedOut) {
                    endSession()
                    throw error
                } catch (error: CloudException.Server) {
                    if (error.message.orEmpty().startsWith("HTTP 400")) endSession()
                    throw error
                }
            val refreshed = result.string("refresh_token")
            if (refreshed != session.refreshToken) store.save(session.copy(refreshToken = refreshed))
            CachedToken(result.string("id_token"), expiry(result.string("expires_in"))).also { cached = it }.token
        }

    /** Forgets the session on this device. Local data stays. */
    suspend fun signOut() {
        mutex.withLock { endSession() }
    }

    private fun endSession() {
        store.clear()
        cached = null
        _account.value = null
    }

    private fun expiry(seconds: String): Long = now() + seconds.toLong() * MILLIS_PER_SECOND

    private fun now(): Long = clock.now().toEpochMilliseconds()

    private class CachedToken(
        val token: String,
        val expiresAt: Long,
    )

    private companion object {
        const val IDENTITY = "https://identitytoolkit.googleapis.com/v1"
        const val SECURE_TOKEN = "https://securetoken.googleapis.com/v1"
        const val REFRESH_MARGIN_MS = 5 * 60 * 1000L
        const val MILLIS_PER_SECOND = 1000L
    }
}

private fun JsonElement.stringOrNull(name: String): String? = jsonObject[name]?.jsonPrimitive?.content

private fun JsonElement.booleanOrNull(name: String): Boolean? =
    jsonObject[name]?.jsonPrimitive?.content?.toBooleanStrictOrNull()

private fun JsonElement.string(name: String): String =
    stringOrNull(name) ?: throw CloudException.Server(HTTP_OK, "Missing $name")
