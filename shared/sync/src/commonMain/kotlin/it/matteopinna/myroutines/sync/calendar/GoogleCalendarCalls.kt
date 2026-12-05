package it.matteopinna.myroutines.sync.calendar

import io.ktor.client.HttpClient
import io.ktor.client.request.header
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import it.matteopinna.myroutines.sync.remote.CloudException
import it.matteopinna.myroutines.sync.remote.jsonCall
import kotlinx.serialization.json.JsonElement

private const val HTTP_FORBIDDEN = 403
private val RATE_LIMITED = listOf("Rate Limit", "rateLimitExceeded", "usageLimits", "Quota")

/** Authorised calls to the Calendar API, with its way of saying "too many" and "consent missing". */
internal class GoogleCalendarCalls(
    private val http: HttpClient,
    private val tokens: CalendarTokens,
) {
    /** One call with a fresh token; a refused token is dropped and the call tried once more. */
    suspend fun call(
        method: HttpMethod,
        url: String,
        body: String? = null,
        ifMatch: String? = null,
    ): JsonElement {
        val token = tokens.accessToken()
        return try {
            send(method, url, body, ifMatch, token)
        } catch (_: CloudException.SignedOut) {
            tokens.invalidate(token)
            send(method, url, body, ifMatch, tokens.accessToken())
        }
    }

    private suspend fun send(
        method: HttpMethod,
        url: String,
        body: String?,
        ifMatch: String?,
        token: String,
    ): JsonElement =
        try {
            http.jsonCall(method, url, body) {
                header(HttpHeaders.Authorization, "Bearer $token")
                ifMatch?.let { header(HttpHeaders.IfMatch, it) }
            }
        } catch (error: CloudException.Server) {
            val detail = error.message.orEmpty()
            // Calendar reports its rate limits as 403 with a reason, not as 429.
            if (error.status == HTTP_FORBIDDEN && RATE_LIMITED.any { it in detail }) {
                throw CloudException.QuotaExceeded()
            }
            // The user unticked the calendar on Google's consent page: only a new consent fixes it.
            if (error.status == HTTP_FORBIDDEN && CALENDAR_SCOPE_MISSING.any { it in detail }) {
                throw CloudException.SignedOut(detail)
            }
            throw error
        }
}
