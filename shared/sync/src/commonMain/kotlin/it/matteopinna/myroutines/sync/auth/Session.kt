package it.matteopinna.myroutines.sync.auth

import kotlinx.coroutines.flow.StateFlow
import kotlinx.serialization.Serializable

/** The signed-in account and a fresh token for the cloud; what the sync engine needs from authentication. */
interface SessionTokens {
    val account: StateFlow<Account?>

    suspend fun idToken(): String
}

/** The signed-in account, as shown in the UI. */
data class Account(
    val uid: String,
    val email: String,
)

/** What survives a restart: the Firebase refresh token, kept in platform-protected storage. */
@Serializable
data class StoredSession(
    val uid: String,
    val email: String,
    val refreshToken: String,
)

/** Android Keystore or Windows DPAPI underneath; nothing is written in clear. */
interface SessionStore {
    fun load(): StoredSession?

    fun save(session: StoredSession)

    fun clear()
}

/** Obtains a Google ID token for the Firebase sign-in, through the platform's own flow. */
fun interface GoogleSignIn {
    /** Throws [SignInCancelled] when the user backs out. */
    suspend fun idToken(): String
}

class SignInCancelled : Exception("Sign-in cancelled")

/** The Google flow failed for a reason the user can act on (no account, network, configuration). */
class SignInFailed(
    message: String,
    cause: Throwable? = null,
) : Exception(message, cause)

/**
 * Google refused this copy of the app: on Android its package and signing key are not registered in the Google
 * project (a debug APK from CI, for example). Nothing the user can fix from the app (docs/setup-account.md).
 */
class AppNotRegistered(
    cause: Throwable? = null,
) : Exception("App not registered with Google", cause)

/** On Google's consent page the user left out some of the access the app asked for. */
class ScopesNotGranted : Exception("Scopes not granted")
