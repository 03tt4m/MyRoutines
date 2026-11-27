package it.matteopinna.myroutines.sync.remote

/** Failures of the cloud, typed so the sync can react: wait, ask to sign in again, or retry later. */
sealed class CloudException(
    message: String,
    cause: Throwable? = null,
) : Exception(message, cause) {
    /** No network or the server did not answer. */
    class Offline(
        cause: Throwable,
    ) : CloudException("Offline", cause)

    /** The free daily quota is used up (HTTP 429): nothing more until it resets. */
    class QuotaExceeded : CloudException("Quota exceeded")

    /** The session is no longer valid: revoked, account disabled or removed. */
    class SignedOut(
        detail: String,
    ) : CloudException(detail)

    class Server(
        val status: Int,
        detail: String,
    ) : CloudException("HTTP $status: $detail")
}
