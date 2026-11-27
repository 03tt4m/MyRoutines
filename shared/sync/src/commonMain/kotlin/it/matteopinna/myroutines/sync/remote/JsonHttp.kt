package it.matteopinna.myroutines.sync.remote

import io.ktor.client.HttpClient
import io.ktor.client.request.HttpRequestBuilder
import io.ktor.client.request.request
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpMethod
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

internal val cloudJson = Json { ignoreUnknownKeys = true }

/** One JSON call to a Google API, with errors mapped to [CloudException]. */
internal suspend fun HttpClient.jsonCall(
    method: HttpMethod,
    url: String,
    body: String? = null,
    contentType: ContentType = ContentType.Application.Json,
    configure: HttpRequestBuilder.() -> Unit = {},
): JsonElement {
    val response =
        try {
            request(url) {
                this.method = method
                if (body != null) {
                    contentType(contentType)
                    setBody(body)
                }
                configure()
            }
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            // DNS, TLS, timeouts and refused connections all mean the same thing to the sync: try later.
            throw CloudException.Offline(error)
        }
    val text = response.bodyAsText()
    val status = response.status.value
    if (response.status.isSuccess()) return cloudJson.parseToJsonElement(text.ifBlank { "{}" })
    val detail = errorDetail(text)
    throw when {
        status == HTTP_TOO_MANY || "RESOURCE_EXHAUSTED" in detail || "QUOTA_EXCEEDED" in detail -> {
            CloudException
                .QuotaExceeded()
        }

        status == HTTP_UNAUTHORIZED || detail in SESSION_ERRORS -> {
            CloudException.SignedOut(detail)
        }

        else -> {
            CloudException.Server(status, detail)
        }
    }
}

private fun errorDetail(text: String): String =
    runCatching {
        val error = cloudJson.parseToJsonElement(text).jsonObject["error"]
        error
            ?.jsonObject
            ?.get("status")
            ?.jsonPrimitive
            ?.content
            ?: error
                ?.jsonObject
                ?.get("message")
                ?.jsonPrimitive
                ?.content
            ?: error?.jsonPrimitive?.content
    }.getOrNull() ?: text.take(MAX_DETAIL)

private const val HTTP_TOO_MANY = 429
private const val HTTP_UNAUTHORIZED = 401
private const val MAX_DETAIL = 200

/** Secure Token API answers 400 with these when the refresh token can no longer be used. */
private val SESSION_ERRORS =
    setOf(
        "TOKEN_EXPIRED",
        "USER_DISABLED",
        "USER_NOT_FOUND",
        "INVALID_REFRESH_TOKEN",
        "invalid_grant",
        "UNAUTHENTICATED",
    )
