package it.matteopinna.myroutines.sync.calendar

import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.toByteArray
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put

/** Google Calendar in memory: every change gets a sequence number, sync tokens are "t<seq>". */
internal class FakeGoogle {
    private var seq = 0
    private val events = linkedMapOf<String, Pair<Int, JsonObject>>()
    var expireTokens = false
    val calendars =
        mutableListOf(
            calendar("calendar-owner@example.com", "Matteo", "owner", primary = true, selected = true),
            calendar("it.italian#holiday", "Festività", "reader", primary = false, selected = false),
        )

    /** Moves received, as (event id, destination calendar). */
    val moves = mutableListOf<Pair<String, String>>()
    var refuseMoves = false

    /** The status the next patches are answered with, without changing anything. */
    var failPatches: Int? = null

    /** The token lacks the calendar scopes: the user unticked them on Google's consent page. */
    var missingScope = false

    fun addCalendar(id: String, title: String, role: String) {
        calendars += calendar(id, title, role, primary = false, selected = false)
    }

    fun put(id: String, fields: Map<String, JsonElement>): JsonObject {
        seq++
        val event =
            JsonObject(
                fields +
                    mapOf(
                        "id" to JsonPrimitive(id),
                        "etag" to JsonPrimitive("\"e$seq\""),
                        "status" to JsonPrimitive("confirmed"),
                    ),
            )
        events[id] = seq to event
        return event
    }

    fun cancel(id: String) {
        seq++
        events[id] = seq to JsonObject(mapOf("id" to JsonPrimitive(id), "status" to JsonPrimitive("cancelled")))
    }

    fun forget(id: String) {
        events.remove(id)
    }

    fun event(id: String): JsonObject? = events[id]?.second

    val client =
        HttpClient(
            MockEngine { request ->
                val path = request.url.encodedPath
                val body = request.body.toByteArray().decodeToString()
                val (status, text) =
                    when {
                        missingScope -> {
                            403 to
                                """{"error":{"code":403,"message":"Insufficient authentication scopes.",""" +
                                """"status":"PERMISSION_DENIED",""" +
                                """"details":[{"reason":"ACCESS_TOKEN_SCOPE_INSUFFICIENT"}]}}"""
                        }

                        path.endsWith("/users/me/calendarList") -> {
                            200 to buildJsonObject { put("items", JsonArray(calendars)) }.toString()
                        }

                        request.method == HttpMethod.Get && path.endsWith("/instances") -> {
                            instances(path.removeSuffix("/instances").substringAfterLast('/'))
                        }

                        request.method == HttpMethod.Get && path.endsWith("/events") -> {
                            list(request.url.parameters["syncToken"])
                        }

                        request.method == HttpMethod.Post && path.endsWith("/move") -> {
                            val id = path.removeSuffix("/move").substringAfterLast('/')
                            val current = events[id]?.second
                            when {
                                refuseMoves -> {
                                    403 to "{}"
                                }

                                current == null -> {
                                    404 to "{}"
                                }

                                else -> {
                                    moves += id to request.url.parameters["destination"].orEmpty()
                                    200 to put(id, current).toString()
                                }
                            }
                        }

                        request.method == HttpMethod.Post -> {
                            val fields = Json.parseToJsonElement(body).jsonObject
                            val id = fields["id"]?.jsonPrimitive?.content ?: "g${seq + 1}"
                            if (id in events) 409 to "{}" else 200 to put(id, fields).toString()
                        }

                        request.method == HttpMethod.Put -> {
                            200 to
                                put(path.substringAfterLast('/'), Json.parseToJsonElement(body).jsonObject).toString()
                        }

                        request.method == HttpMethod.Patch && failPatches != null -> {
                            checkNotNull(failPatches) to "{}"
                        }

                        request.method == HttpMethod.Patch -> {
                            val id = path.substringAfterLast('/')
                            val current = events[id]?.second
                            when {
                                current == null || (current.isCancelled() && "confirmed" !in body) -> {
                                    404 to
                                        "{}"
                                }

                                request.headers[HttpHeaders.IfMatch].let {
                                    it != null &&
                                        it != current["etag"]?.jsonPrimitive?.content
                                } -> {
                                    412 to
                                        "{}"
                                }

                                else -> {
                                    200 to put(id, current + Json.parseToJsonElement(body).jsonObject).toString()
                                }
                            }
                        }

                        request.method == HttpMethod.Delete -> {
                            cancel(path.substringAfterLast('/'))
                            204 to ""
                        }

                        request.method == HttpMethod.Get -> {
                            val found = event(path.substringAfterLast('/'))
                            if (found == null) 404 to "{}" else 200 to found.toString()
                        }

                        else -> {
                            400 to "{}"
                        }
                    }
                respond(text, HttpStatusCode.fromValue(status), headersOf(HttpHeaders.ContentType, "application/json"))
            },
        ) { expectSuccess = false }

    private fun instances(seriesId: String): Pair<Int, String> {
        val items =
            events.values.map { it.second }.filter { it["recurringEventId"]?.jsonPrimitive?.content == seriesId }
        return 200 to buildJsonObject { put("items", JsonArray(items)) }.toString()
    }

    /** A deleted occurrence of a series, as the instances list shows it. */
    fun cancelOccurrence(id: String, fields: Map<String, JsonElement>) {
        put(id, fields)
        val (at, event) = events.getValue(id)
        events[id] = at to JsonObject(event + ("status" to JsonPrimitive("cancelled")))
    }

    private fun list(token: String?): Pair<Int, String> {
        if (token != null && expireTokens) return 410 to "{}"
        val since = token?.removePrefix("t")?.toInt() ?: 0
        val items = events.values.filter { (at, _) -> at > since }.map { it.second }
        return 200 to
            buildJsonObject {
                put("items", JsonArray(items))
                put("nextSyncToken", "t$seq")
            }.toString()
    }
}

private fun JsonObject.isCancelled() = this["status"]?.jsonPrimitive?.content == "cancelled"
