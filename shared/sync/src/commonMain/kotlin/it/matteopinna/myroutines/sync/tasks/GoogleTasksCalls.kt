package it.matteopinna.myroutines.sync.tasks

import io.ktor.client.HttpClient
import io.ktor.client.request.header
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import it.matteopinna.myroutines.sync.remote.CloudException
import it.matteopinna.myroutines.sync.remote.jsonCall
import kotlinx.serialization.json.JsonElement

private const val HTTP_FORBIDDEN = 403
private const val HTTP_NOT_FOUND = 404
private val RATE_LIMITED = listOf("Rate Limit", "rateLimitExceeded", "userRateLimitExceeded", "usageLimits", "Quota")
private val SCOPE_MISSING = listOf("ACCESS_TOKEN_SCOPE_INSUFFICIENT", "insufficientPermissions")

/** Authorised calls to the Tasks API, with its way of saying "too many" and "consent missing". */
internal class GoogleTasksCalls(
    private val http: HttpClient,
    private val tokens: TasksTokens,
) {
    /** One call with a fresh token; a refused token is dropped and the call tried once more. */
    suspend fun call(method: HttpMethod, url: String, body: String? = null): JsonElement {
        val token = tokens.accessToken()
        return try {
            send(method, url, body, token)
        } catch (_: CloudException.SignedOut) {
            tokens.invalidate(token)
            send(method, url, body, tokens.accessToken())
        }
    }

    /** Like [call]; null when what it addresses does not exist. */
    suspend fun callIfPresent(method: HttpMethod, url: String, body: String? = null): JsonElement? =
        try {
            call(method, url, body)
        } catch (error: CloudException.Server) {
            if (error.status != HTTP_NOT_FOUND) throw error
            null
        }

    private suspend fun send(method: HttpMethod, url: String, body: String?, token: String): JsonElement =
        try {
            http.jsonCall(method, url, body) { header(HttpHeaders.Authorization, "Bearer $token") }
        } catch (error: CloudException.Server) {
            val detail = error.message.orEmpty()
            if (error.status == HTTP_FORBIDDEN && RATE_LIMITED.any { it in detail }) {
                throw CloudException.QuotaExceeded()
            }
            if (error.status == HTTP_FORBIDDEN && SCOPE_MISSING.any { it in detail }) {
                throw CloudException.SignedOut(detail)
            }
            throw error
        }
}
