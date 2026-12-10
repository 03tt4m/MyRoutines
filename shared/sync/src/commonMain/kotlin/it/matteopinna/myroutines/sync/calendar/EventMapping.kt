package it.matteopinna.myroutines.sync.calendar

import it.matteopinna.myroutines.core.time.ZoneProvider
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.put
import kotlin.time.Instant

/** A Google event as the cache stores it. */
internal data class RemoteEvent(
    val googleId: String,
    val etag: String?,
    val cancelled: Boolean,
    val title: String,
    val notes: String,
    val location: String,
    val startAt: Long,
    val endAt: Long,
    val startDate: String?,
    val endDate: String?,
    val timeZone: String?,
    val busy: Boolean,
    val recurringId: String?,
    val guests: Int,
    val canEdit: Boolean,
    val link: String?,
    /** The colorId on Google ("1" to "11"); null when the event takes its calendar's colour. */
    val colorId: String? = null,
    /** The custom label; "" to take it off, null when the event has none (ADR 0047). */
    val labelId: String? = null,
)

/** The fields of a local event that go to Google. All-day events have dates, timed ones instants. */
internal data class LocalEventFields(
    val title: String,
    val notes: String,
    val location: String,
    val startAt: Long,
    val endAt: Long,
    val startDate: String?,
    val endDate: String?,
    val timeZone: String?,
    val colorId: String? = null,
    /** The custom label; "" to take it off, null when the event has none (ADR 0047). */
    val labelId: String? = null,
)

/** Kinds of Google events the app shows but leaves alone (birthdays, events from Gmail, working location). */
private val EDITABLE_TYPES = setOf("default", "outOfOffice", "focusTime")
private const val HIDDEN_TYPE = "workingLocation"

/** Null for what the calendar does not show (working location) or cannot place (no start). */
internal fun JsonObject.toRemoteEvent(): RemoteEvent? {
    val id = string("id") ?: return null
    val type = string("eventType") ?: "default"
    // Copies of the app's own events are already shown as internal events.
    if (string("status") == "cancelled" || EventCopies.isCopy(id) || type == HIDDEN_TYPE) return cancelledEvent(id)
    val start = this["start"] as? JsonObject ?: return null
    val end = this["end"] as? JsonObject ?: start
    val startDate = start.string("date")
    val startAt = start.instant() ?: return null
    return RemoteEvent(
        googleId = id,
        etag = string("etag"),
        cancelled = false,
        title = string("summary").orEmpty(),
        notes = string("description").orEmpty(),
        location = string("location").orEmpty(),
        startAt = startAt,
        endAt = end.instant() ?: startAt,
        startDate = startDate,
        endDate = end.string("date") ?: startDate,
        timeZone = start.string("timeZone"),
        busy = string("transparency") != "transparent",
        recurringId = string("recurringEventId"),
        guests = guestCount(),
        canEdit = canEdit(type),
        link = string("htmlLink"),
        colorId = string("colorId"),
        labelId = string("eventLabelId")?.ifBlank { null },
    )
}

/** The other people invited: neither the user nor a room. */
private fun JsonObject.guestCount(): Int =
    (this["attendees"] as? JsonArray).orEmpty().count {
        val person = it.jsonObject
        person.string("self") != "true" && person.string("resource") != "true"
    }

private fun JsonObject.canEdit(type: String): Boolean {
    val organizer = this["organizer"]
    val organizerIsMe = (organizer as? JsonObject)?.string("self") == "true"
    return type in EDITABLE_TYPES &&
        string("locked") != "true" &&
        (organizerIsMe || string("guestsCanModify") == "true" || organizer == null)
}

private fun cancelledEvent(id: String) =
    RemoteEvent(id, null, true, "", "", "", 0, 0, null, null, null, false, null, 0, false, null, null)

private fun JsonObject.instant(): Long? {
    string("dateTime")?.let { return runCatching { Instant.parse(it).toEpochMilliseconds() }.getOrNull() }
    return string("date")?.let { dayStartUtc(it) }
}

/** All-day events are placed at UTC midnight in the cache; their real days are the ISO dates. */
internal fun dayStartUtc(date: String): Long? =
    runCatching { LocalDate.parse(date).atStartOfDayIn(TimeZone.UTC).toEpochMilliseconds() }.getOrNull()

/** The body of an insert or a patch. Switching between timed and all-day clears the other field. */
internal fun LocalEventFields.toGoogleBody(zones: ZoneProvider): JsonObject =
    buildJsonObject {
        put("summary", title)
        put("description", notes)
        put("location", location)
        put("start", moment(startDate, startAt, zones))
        put("end", moment(endDate, endAt, zones))
        // A label replaces the colorId, which Google then ignores.
        when {
            labelId != null -> put("eventLabelId", labelId)
            colorId != null -> put("colorId", colorId)
            else -> put("colorId", JsonNull)
        }
    }

private fun LocalEventFields.moment(
    date: String?,
    at: Long,
    zones: ZoneProvider,
): JsonObject =
    buildJsonObject {
        if (date != null) {
            put("date", date)
            put("dateTime", JsonNull)
            put("timeZone", JsonNull)
        } else {
            put("dateTime", Instant.fromEpochMilliseconds(at).toString())
            put("timeZone", timeZone ?: zones.current().id)
            put("date", JsonNull)
        }
    }
