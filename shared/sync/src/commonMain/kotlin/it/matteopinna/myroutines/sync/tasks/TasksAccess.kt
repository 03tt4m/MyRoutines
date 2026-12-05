package it.matteopinna.myroutines.sync.tasks

/** Scope registered on the consent screen (docs/setup-account.md §3.2). */
internal val TASKS_SCOPES = listOf("https://www.googleapis.com/auth/tasks")

/**
 * Access to the Tasks API on this device (ADR 0016), granted apart from Calendar, Drive and the sync account:
 * Play services on Android, a refresh token kept with DPAPI on Windows.
 */
interface TasksTokens {
    /** False when this build has no Google client for the platform. */
    val available: Boolean

    /** A valid access token, without any UI. [it.matteopinna.myroutines.sync.remote.CloudException.SignedOut] when access must be granted again. */
    suspend fun accessToken(): String

    /** Google refused [token]: the next [accessToken] gets a fresh one. */
    suspend fun invalidate(token: String)

    /** Forgets the grant on this device and revokes it at Google when possible. */
    suspend fun revoke()
}

/** The interactive grant for Google Tasks, through the platform's consent screen. */
fun interface TasksConsent {
    suspend fun grant()
}
