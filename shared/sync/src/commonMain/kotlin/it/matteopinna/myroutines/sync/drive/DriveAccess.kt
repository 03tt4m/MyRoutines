package it.matteopinna.myroutines.sync.drive

/**
 * Drive scope (ADR 0015): only the files this app created, so the backups and nothing else of the user's Drive.
 * Non-sensitive for Google: no app verification needed. Registered on the consent screen (docs/setup-account.md).
 */
internal val DRIVE_SCOPES = listOf("https://www.googleapis.com/auth/drive.file")

/**
 * Access to the Drive API on this device, granted apart from Calendar and from the sync account: Play
 * services on Android, a refresh token kept with DPAPI on Windows (same mechanism as ADR 0008).
 */
interface DriveTokens {
    /** False when this build has no Google client for the platform. */
    val available: Boolean

    /** A valid access token, without any UI. [it.matteopinna.myroutines.sync.remote.CloudException.SignedOut] when access must be granted again. */
    suspend fun accessToken(): String

    /** Google refused [token]: the next [accessToken] gets a fresh one. */
    suspend fun invalidate(token: String)

    /** Forgets the grant on this device and revokes it at Google when possible. */
    suspend fun revoke()
}

/** The interactive grant for Drive, through the platform's consent screen. */
fun interface DriveConsent {
    suspend fun grant()
}
