package it.matteopinna.myroutines.sync.calendar

import io.ktor.http.encodeURLParameter
import kotlinx.serialization.json.JsonObject

internal const val CALENDAR_API = "https://www.googleapis.com/calendar/v3"

internal fun notify(guests: Boolean) = listOf("sendUpdates" to if (guests) "all" else "none")

/** What a write must declare so Google keeps, or reads, the parts of [body] it would otherwise ignore. */
internal fun keep(body: JsonObject) =
    listOfNotNull(
        ("conferenceDataVersion" to "1").takeIf { "conferenceData" in body },
        ("supportsAttachments" to "true").takeIf { "attachments" in body },
        ("eventLabelVersion" to "1").takeIf { "eventLabelId" in body },
    )

internal fun List<Pair<String, String>>.asQuery(): String =
    if (isEmpty()) "" else "?" + joinToString("&") { (name, value) -> "$name=${value.encodeURLParameter()}" }
