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

    /**
     * Firestore refused the request for this account: the rules turn away a revoked session (ADR 0026). Like an
     * expired session, the way back is to sign in again.
     */
    class AccessDenied(
        detail: String,
        cause: Throwable? = null,
    ) : CloudException(detail, cause)

    /** The cloud data was deleted from another device after this one last synced (ADR 0034). */
    class WasReset : CloudException("Cloud data was deleted")

    class Server(
        val status: Int,
        detail: String,
    ) : CloudException("HTTP $status: $detail")
}

/** Firestore answers 403 PERMISSION_DENIED when the rules refuse; a disabled API is a different 403. */
internal suspend fun <T> deniedAsRevoked(call: suspend () -> T): T =
    try {
        call()
    } catch (error: CloudException.Server) {
        val refused = error.status == HTTP_FORBIDDEN && "PERMISSION_DENIED" in error.message.orEmpty()
        if (refused && "SERVICE_DISABLED" !in error.message.orEmpty()) {
            throw CloudException.AccessDenied(error.message.orEmpty(), error)
        }
        throw error
    }

private const val HTTP_FORBIDDEN = 403
