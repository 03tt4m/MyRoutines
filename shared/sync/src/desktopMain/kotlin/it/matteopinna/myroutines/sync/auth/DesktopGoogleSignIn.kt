package it.matteopinna.myroutines.sync.auth

import io.ktor.client.HttpClient
import it.matteopinna.myroutines.core.i18n.AppLanguage
import it.matteopinna.myroutines.sync.config.SyncConfig
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.net.URI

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
            ?: throw SignInFailed(
                AppLanguage.current().pick(
                    "Google non ha restituito il token",
                    "Google did not return the token",
                    "Google no ha devuelto el token",
                ),
            )
    }

    private companion object {
        // Must match the redirect URI registered on the Web client: http://127.0.0.1:8770
        const val WEB_LOOPBACK_PORT = 8770
    }
}
