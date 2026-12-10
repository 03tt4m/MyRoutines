package it.matteopinna.myroutines.sync.calendar

import io.ktor.http.HttpMethod
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject

/** `calendars/{id}` of the fake Google Calendar: one resource, replaced whole by a PUT. */
internal class FakeGoogleLabels {
    var resource: JsonObject = JsonObject(emptyMap())

    fun handles(path: String) = path.substringBeforeLast('/').endsWith("/calendars")

    fun answer(method: HttpMethod, body: String): Pair<Int, String> {
        if (method == HttpMethod.Put) resource = Json.parseToJsonElement(body).jsonObject
        return 200 to resource.toString()
    }
}
