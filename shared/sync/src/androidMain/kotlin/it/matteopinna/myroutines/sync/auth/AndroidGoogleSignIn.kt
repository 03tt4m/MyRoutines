package it.matteopinna.myroutines.sync.auth

import android.content.Context
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import it.matteopinna.myroutines.core.i18n.AppLanguage
import it.matteopinna.myroutines.sync.config.SyncConfig

/**
 * "Accedi con Google" through Credential Manager. The token's audience is the Web client created by
 * Firebase, which is what Firebase Authentication accepts. Needs the release signature registered in Firebase.
 */
internal class AndroidGoogleSignIn(
    private val activityContext: Context,
    private val config: SyncConfig,
) : GoogleSignIn {
    @Suppress("ThrowsCount") // Each failure of the provider becomes its own error.
    override suspend fun idToken(): String {
        val request =
            GetCredentialRequest
                .Builder()
                .addCredentialOption(GetSignInWithGoogleOption.Builder(config.webClientId).build())
                .build()
        val credential =
            try {
                CredentialManager.create(activityContext).getCredential(activityContext, request).credential
            } catch (_: GetCredentialCancellationException) {
                throw SignInCancelled()
            } catch (error: NoCredentialException) {
                throw SignInFailed(
                    AppLanguage.current().pick(
                        "nessun account Google disponibile su questo dispositivo",
                        "no Google account available on this device",
                        "no hay ninguna cuenta de Google en este dispositivo",
                    ),
                    error,
                )
            } catch (error: GetCredentialException) {
                // "[28444] Developer console is not set up correctly": package and key not registered at Google.
                if (DEVELOPER_ERROR in error.message.orEmpty()) throw AppNotRegistered(error)
                throw SignInFailed(error.message ?: error.type, error)
            }
        if (credential is CustomCredential &&
            credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
        ) {
            return GoogleIdTokenCredential.createFrom(credential.data).idToken
        }
        throw SignInFailed(
            AppLanguage.current().pick(
                "risposta inattesa da Google",
                "unexpected answer from Google",
                "respuesta inesperada de Google",
            ),
        )
    }
}

private const val DEVELOPER_ERROR = "28444"
