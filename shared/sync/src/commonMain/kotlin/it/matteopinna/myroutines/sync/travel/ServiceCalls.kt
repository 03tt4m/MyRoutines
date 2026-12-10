package it.matteopinna.myroutines.sync.travel

import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsText
import io.ktor.http.isSuccess
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonObject

private const val UNAUTHORIZED = 401
private const val FORBIDDEN = 403
private const val TOO_MANY = 429

/** The service said no to the key, or the quota of the day is used up. */
internal class RefusedException : Exception()

internal suspend fun HttpResponse.jsonBody(): JsonObject {
    if (status.value == UNAUTHORIZED || status.value == FORBIDDEN || status.value == TOO_MANY) {
        throw RefusedException()
    }
    check(status.isSuccess()) { "HTTP ${status.value}" }
    return Json.parseToJsonElement(bodyAsText()).jsonObject
}

internal fun JsonObject.child(name: String): JsonObject? = get(name) as? JsonObject

internal fun JsonObject.list(name: String): List<JsonElement> = (get(name) as? JsonArray).orEmpty()

internal fun JsonObject.text(name: String): String = (get(name) as? JsonPrimitive)?.content.orEmpty()
