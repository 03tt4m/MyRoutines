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
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject

internal val cloudJson = Json { ignoreUnknownKeys = true }

/** One JSON call to a Google API, with errors mapped to [CloudException]. */
internal suspend fun HttpClient.jsonCall(
    method: HttpMethod,
    url: String,
    body: String? = null,
    contentType: ContentType = ContentType.Application.Json,
    configure: HttpRequestBuilder.() -> Unit = {},
): JsonElement = cloudJson.parseToJsonElement(textCall(method, url, body, contentType, configure).ifBlank { "{}" })

/** Like [jsonCall], but the answer comes back as sent: a downloaded file must keep its exact bytes. */
@Suppress("ThrowsCount") // Each failure of the provider becomes its own error.
internal suspend fun HttpClient.textCall(
    method: HttpMethod,
    url: String,
    body: String? = null,
    contentType: ContentType = ContentType.Application.Json,
    configure: HttpRequestBuilder.() -> Unit = {},
): String {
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
        } catch (
            @Suppress("TooGenericExceptionCaught") error: Exception,
        ) {
            // DNS, TLS, timeouts and refused connections all mean the same thing to the sync: try later.
            throw CloudException.Offline(error)
        }
    val text = response.bodyAsText()
    val status = response.status.value
    if (response.status.isSuccess()) return text
    val parts = errorParts(text)
    val detail = parts.joinToString(": ").ifBlank { text.take(MAX_DETAIL) }
    throw when {
        status == HTTP_TOO_MANY || parts.any { "RESOURCE_EXHAUSTED" in it || "QUOTA_EXCEEDED" in it } -> {
            CloudException.QuotaExceeded()
        }

        status == HTTP_UNAUTHORIZED || parts.any { it.substringBefore(' ') in SESSION_ERRORS } -> {
            CloudException.SignedOut(detail)
        }

        else -> {
            CloudException.Server(status, detail)
        }
    }
}

/**
 * What Google says went wrong, most general first. Google APIs answer `{"error": {"status", "message",
 * "errors": [{"reason"}], "details": [{"reason"}]}}`; the OAuth endpoints `{"error": "...",
 * "error_description": "..."}`. The reasons tell apart causes that share a status, such as a disabled API and a
 * missing scope, both 403.
 */
internal fun errorParts(text: String): List<String> =
    runCatching {
        val root = cloudJson.parseToJsonElement(text).jsonObject
        when (val error = root["error"]) {
            is JsonPrimitive -> {
                listOfNotNull(error.contentOrNull, root.text("error_description"))
            }

            is JsonObject -> {
                val reasons =
                    listOf("errors", "details").flatMap { list ->
                        (error[list] as? JsonArray).orEmpty().mapNotNull { (it as? JsonObject)?.text("reason") }
                    }
                listOfNotNull(error.text("status"), error.text("message")) + reasons
            }

            else -> {
                emptyList()
            }
        }
    }.getOrDefault(emptyList()).filter { it.isNotBlank() }.distinct()

private fun JsonObject.text(name: String): String? = (this[name] as? JsonPrimitive)?.contentOrNull

private const val HTTP_TOO_MANY = 429
private const val HTTP_UNAUTHORIZED = 401
private const val MAX_DETAIL = 200

/** Secure Token API and Google OAuth answer 400 with these when the refresh token can no longer be used. */
private val SESSION_ERRORS =
    setOf(
        "TOKEN_EXPIRED",
        "USER_DISABLED",
        "USER_NOT_FOUND",
        "INVALID_REFRESH_TOKEN",
        "invalid_grant",
        "UNAUTHENTICATED",
    )
