package it.matteopinna.myroutines.sync.calendar

/** Scopes registered on the consent screen (docs/setup-account.md §3.2): the list, the events and the labels. */
internal val CALENDAR_SCOPES =
    listOf(
        "https://www.googleapis.com/auth/calendar.calendarlist.readonly",
        "https://www.googleapis.com/auth/calendar.events",
        // The labels of a calendar are read and written on the calendar itself (ADR 0047).
        "https://www.googleapis.com/auth/calendar.calendars",
    )

/** Google's reasons for a token without the calendar scopes (unticked on the consent page), HTTP 403. */
internal val CALENDAR_SCOPE_MISSING = listOf("ACCESS_TOKEN_SCOPE_INSUFFICIENT", "insufficientPermissions")

/**
 * Access to the Calendar API on this device (ADR 0008): Play services on Android, a refresh token kept with
 * DPAPI on Windows. Independent of the Firebase account: Calendar works without the cloud sync.
 */
interface CalendarTokens {
    /** False when this build has no Google client for the platform. */
    val available: Boolean

    /** A valid access token, without any UI. [CloudException.SignedOut] when access must be granted again. */
    suspend fun accessToken(): String

    /** Google refused [token]: the next [accessToken] gets a fresh one. */
    suspend fun invalidate(token: String)

    /** Forgets the grant on this device and revokes it at Google when possible. */
    suspend fun revoke()
}

/** The interactive grant, through the platform's consent screen. */
fun interface CalendarConsent {
    /** Throws [it.matteopinna.myroutines.sync.auth.SignInCancelled] or [it.matteopinna.myroutines.sync.auth.SignInFailed]. */
    suspend fun grant()
}
