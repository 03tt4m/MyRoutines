package it.matteopinna.myroutines.sync.calendar

import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.toByteArray
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import it.matteopinna.myroutines.core.storage.KeyValueStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

internal class MemoryStore : KeyValueStore {
    val values = MutableStateFlow(emptyMap<String, String>())

    override fun observe(key: String): Flow<String?> = values.map { it[key] }

    override suspend fun put(key: String, value: String) {
        values.value += key to value
    }
}

/** Google events by (calendar, id); a second insert with the same id answers 409, as Google does. */
internal class CopyGoogle {
    val events = mutableMapOf<Pair<String, String>, JsonObject>()
    var calls = 0

    val client =
        HttpClient(
            MockEngine { request ->
                calls++
                val parts = request.url.encodedPath.split('/')
                val calendar = parts[parts.indexOf("calendars") + 1]
                val body = request.body.toByteArray().decodeToString()
                val status =
                    when (request.method) {
                        HttpMethod.Post -> {
                            val event = Json.parseToJsonElement(body).jsonObject
                            val key = calendar to event["id"]!!.jsonPrimitive.content
                            if (key in events) {
                                409
                            } else {
                                events[key] = event
                                200
                            }
                        }

                        HttpMethod.Put -> {
                            events[calendar to parts.last()] = Json.parseToJsonElement(body).jsonObject
                            200
                        }

                        HttpMethod.Delete -> {
                            if (events.remove(calendar to parts.last()) == null) 404 else 204
                        }

                        else -> {
                            400
                        }
                    }
                respond("{}", HttpStatusCode.fromValue(status), headersOf(HttpHeaders.ContentType, "application/json"))
            },
        ) { expectSuccess = false }
}
