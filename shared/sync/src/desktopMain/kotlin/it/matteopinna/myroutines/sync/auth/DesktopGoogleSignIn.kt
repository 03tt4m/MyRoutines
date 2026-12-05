package it.matteopinna.myroutines.sync.auth

import com.sun.net.httpserver.HttpServer
import io.ktor.client.HttpClient
import io.ktor.http.ContentType
import io.ktor.http.HttpMethod
import io.ktor.http.encodeURLParameter
import it.matteopinna.myroutines.sync.config.SyncConfig
import it.matteopinna.myroutines.sync.remote.jsonCall
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.awt.Desktop
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.URI
import java.net.URLDecoder
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64

/** Google sign-in for Firebase on Windows: the loopback flow with the OpenID scopes, for an ID token. */
internal class DesktopGoogleSignIn(
    private val http: HttpClient,
    private val config: SyncConfig,
) : GoogleSignIn {
    override suspend fun idToken(): String {
        // The Web client is the audience Firebase Authentication accepts for signInWithIdp (docs/setup-account.md).
        // A Web client needs a registered redirect URI, so the loopback uses a fixed port added in Google Cloud.
        val result =
            LoopbackAuthorization(
                http,
                config,
                config.webClientId,
                config.webClientSecret,
                fixedPort = WEB_LOOPBACK_PORT,
            ).authorize("openid email profile")
        return result.jsonObject["id_token"]?.jsonPrimitive?.content
            ?: throw SignInFailed("Google non ha restituito il token")
    }

    private companion object {
        // Must match the redirect URI registered on the Web client: http://127.0.0.1:8770
        const val WEB_LOOPBACK_PORT = 8770
    }
}

/**
 * Google authorization for a desktop app (RFC 8252): the system browser opens Google's page, which redirects
 * to a one-shot server on 127.0.0.1; the code is exchanged with PKCE. Returns Google's token response.
 */
internal class LoopbackAuthorization(
    private val http: HttpClient,
    private val config: SyncConfig,
    // Which OAuth client to use. Defaults to the Desktop client (Calendar); the Firebase sign-in passes
    // the Web client so the ID token audience matches what Firebase Authentication accepts.
    private val clientId: String = config.desktopClientId,
    private val clientSecret: String = config.desktopClientSecret,
    // A Web client only accepts redirect URIs registered exactly, so the sign-in binds a fixed port that
    // the user adds to the Web client (docs/setup-account.md §3.4). Null keeps the random port (Desktop).
    private val fixedPort: Int? = null,
) {
    @Suppress("ThrowsCount") // Each failure of the provider becomes its own error.
    suspend fun authorize(scope: String, extra: List<Pair<String, String>> = emptyList()): JsonElement {
        if (clientId.isBlank()) throw SignInFailed("client Google non configurato")
        val verifier = randomToken()
        val state = randomToken()
        val server =
            try {
                HttpServer.create(InetSocketAddress(InetAddress.getLoopbackAddress(), fixedPort ?: 0), 0)
            } catch (_: java.io.IOException) {
                throw SignInFailed("porta $fixedPort occupata: chiudi il programma che la usa e riprova")
            }
        val redirect = "http://127.0.0.1:${server.address.port}"
        val reply = CompletableDeferred<Map<String, String>>()
        server.createContext("/") { exchange ->
            val params = parseQuery(exchange.requestURI.rawQuery)
            val done = "code" in params || "error" in params
            val page = if (done) PAGE_DONE else PAGE_WAIT
            val bytes = page.encodeToByteArray()
            exchange.responseHeaders.add("Content-Type", "text/html; charset=utf-8")
            exchange.sendResponseHeaders(if (done) HTTP_OK else HTTP_NOT_FOUND, bytes.size.toLong())
            exchange.responseBody.use { it.write(bytes) }
            if (done) reply.complete(params)
        }
        server.start()
        try {
            openBrowser(authorizationUrl(redirect, challenge(verifier), state, scope, extra))
            val params =
                try {
                    withTimeout(TIMEOUT_MS) { reply.await() }
                } catch (_: TimeoutCancellationException) {
                    throw SignInCancelled()
                }
            params["error"]?.let { error ->
                if (error ==
                    "access_denied"
                ) {
                    throw SignInCancelled()
                } else {
                    throw SignInFailed(error)
                }
            }
            if (params["state"] != state) throw SignInFailed("risposta non valida")
            return exchange(params.getValue("code"), verifier, redirect)
        } finally {
            server.stop(0)
        }
    }

    private suspend fun exchange(code: String, verifier: String, redirect: String): JsonElement {
        val form =
            listOf(
                "code" to code,
                "client_id" to clientId,
                "client_secret" to clientSecret,
                "redirect_uri" to redirect,
                "grant_type" to "authorization_code",
                "code_verifier" to verifier,
            ).joinToString("&") { (name, value) -> "$name=${value.encodeURLParameter()}" }
        return http.jsonCall(HttpMethod.Post, TOKEN_URL, form, ContentType.Application.FormUrlEncoded)
    }

    private fun authorizationUrl(
        redirect: String,
        challenge: String,
        state: String,
        scope: String,
        extra: List<Pair<String, String>>,
    ): String =
        AUTH_URL + "?" +
            listOf(
                "client_id" to clientId,
                "redirect_uri" to redirect,
                "response_type" to "code",
                "scope" to scope,
                "code_challenge" to challenge,
                "code_challenge_method" to "S256",
                "state" to state,
                "prompt" to "select_account",
            ).filter { (name, _) -> extra.none { it.first == name } }
                .plus(extra)
                .joinToString("&") { (name, value) -> "$name=${value.encodeURLParameter()}" }

    private suspend fun openBrowser(url: String) =
        withContext(Dispatchers.IO) {
            if (!Desktop.isDesktopSupported() || !Desktop.getDesktop().isSupported(Desktop.Action.BROWSE)) {
                throw SignInFailed("non riesco ad aprire il browser")
            }
            Desktop.getDesktop().browse(URI(url))
        }

    companion object {
        const val TOKEN_URL = "https://oauth2.googleapis.com/token"
        private const val AUTH_URL = "https://accounts.google.com/o/oauth2/v2/auth"
        private const val TIMEOUT_MS = 5 * 60 * 1000L
        private const val HTTP_OK = 200
        private const val HTTP_NOT_FOUND = 404
        private const val TOKEN_BYTES = 32
        private const val PAGE_DONE =
            "<!doctype html><html lang=\"it\"><meta charset=\"utf-8\"><title>MyRoutines</title>" +
                "<body style=\"font-family:system-ui;margin:48px\"><h2>Fatto</h2>" +
                "<p>Puoi chiudere questa scheda e tornare a MyRoutines.</p></body></html>"
        private const val PAGE_WAIT = "<!doctype html><title>MyRoutines</title>"

        private val random = SecureRandom()

        private fun randomToken(): String = base64Url(ByteArray(TOKEN_BYTES).also(random::nextBytes))

        private fun challenge(verifier: String): String =
            base64Url(
                MessageDigest.getInstance("SHA-256").digest(verifier.toByteArray()),
            )

        private fun base64Url(bytes: ByteArray): String = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes)

        private fun parseQuery(query: String?): Map<String, String> =
            query
                .orEmpty()
                .split('&')
                .filter { '=' in it }
                .associate { part ->
                    val (name, value) = part.split('=', limit = 2)
                    URLDecoder.decode(name, Charsets.UTF_8) to URLDecoder.decode(value, Charsets.UTF_8)
                }
    }
}
