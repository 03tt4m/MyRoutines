package it.matteopinna.myroutines.sync.calendar

import io.ktor.http.HttpMethod
import io.ktor.http.encodeURLPathPart
import it.matteopinna.myroutines.core.calendar.CalendarLabel
import it.matteopinna.myroutines.database.Google_calendar
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import it.matteopinna.myroutines.sync.remote.CloudException
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.put

/** The custom labels of the calendars (ADR 0047): downloaded with the calendar list, written on request. */
internal class GoogleLabelSync(
    private val database: MyRoutinesDatabase,
    private val api: GoogleCalendarApi,
) {
    private val queries get() = database.googleLabelQueries

    /** Labels are an extra: a calendar that does not give them keeps what the cache has. */
    suspend fun refresh() {
        database.googleCalendarQueries
            .selectCalendars()
            .executeAsList()
            .filter { it.selected == 1L && it.access_role in LABEL_ROLES }
            .forEach { calendar ->
                try {
                    store(calendar.id, api.calls.call(HttpMethod.Get, url(calendar)).jsonObject)
                } catch (_: CloudException.Server) {
                    // Not given for this calendar.
                } catch (_: CloudException.SignedOut) {
                    // The access was granted before labels existed: connecting again brings them.
                }
            }
    }

    /**
     * Replaces the labels of [calendar] with [labels]. Google replaces the whole calendar resource, so what it
     * has now is sent back with only the labels changed.
     */
    suspend fun save(calendar: Google_calendar, labels: List<CalendarLabel>) {
        val current = api.calls.call(HttpMethod.Get, url(calendar)).jsonObject
        val body = JsonObject(current + ("labelProperties" to labelProperties(labels)))
        store(calendar.id, api.calls.call(HttpMethod.Put, url(calendar), body.toString()).jsonObject)
    }

    private fun store(calendarId: String, resource: JsonObject) {
        val labels = (resource["labelProperties"] as? JsonObject)?.get("eventLabels") as? JsonArray
        database.transaction {
            queries.deleteOfCalendar(calendarId)
            labels.orEmpty().forEachIndexed { position, element ->
                val label = element.jsonObject
                val id = label.string("id") ?: return@forEachIndexed
                val color = parseColor(label.string("backgroundColor"))
                queries.insertLabel(calendarId, id, label.string("name").orEmpty(), color.toLong(), position.toLong())
            }
        }
    }

    private fun labelProperties(labels: List<CalendarLabel>): JsonObject =
        buildJsonObject {
            put(
                "eventLabels",
                JsonArray(
                    labels.map { label ->
                        buildJsonObject {
                            if (label.id.isNotBlank()) put("id", label.id)
                            put("name", label.name.trim().take(CalendarLabel.MAX_NAME))
                            put("backgroundColor", hex(label.color))
                        }
                    },
                ),
            )
        }

    private fun url(calendar: Google_calendar) = "$CALENDAR_API/calendars/${calendar.google_id.encodeURLPathPart()}"

    private fun hex(color: Int): String = "#" + (color and RGB).toString(HEX).padStart(RGB_DIGITS, '0')

    private companion object {
        val LABEL_ROLES = setOf("owner", "writer")
        const val RGB = 0xFFFFFF
        const val HEX = 16
        const val RGB_DIGITS = 6
    }
}
