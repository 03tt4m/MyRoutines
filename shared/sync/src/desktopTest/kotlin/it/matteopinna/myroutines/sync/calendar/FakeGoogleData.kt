package it.matteopinna.myroutines.sync.calendar

import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

/** Entries of the fake Google Calendar. */
internal fun calendar(id: String, title: String, role: String, primary: Boolean, selected: Boolean) =
    buildJsonObject {
        put("id", id)
        put("summary", title)
        put("accessRole", role)
        put("backgroundColor", "#4285f4")
        put("primary", primary)
        put("selected", selected)
    }

internal fun timed(
    title: String,
    start: String,
    end: String,
    timeZone: String? = null,
): Map<String, JsonElement> =
    mapOf(
        "summary" to JsonPrimitive(title),
        "start" to
            buildJsonObject {
                put("dateTime", start)
                timeZone?.let { put("timeZone", it) }
            },
        "end" to
            buildJsonObject {
                put("dateTime", end)
                timeZone?.let { put("timeZone", it) }
            },
        "organizer" to buildJsonObject { put("self", true) },
    )
