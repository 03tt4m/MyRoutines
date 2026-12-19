package it.matteopinna.myroutines.sync.calendar

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put

/** A Saturday series at 09:00 in Rome, from 31 October 2026, with the next occurrences m_2 and m_3. */
open class GoogleSeriesSplitFixture : GoogleCalendarSyncFixture() {
    internal suspend fun weekly(vararg recurrence: String) {
        google.put(
            "m",
            timed("Corso", "2026-10-31T08:00:00Z", "2026-10-31T09:00:00Z", "Europe/Rome") +
                ("recurrence" to JsonArray(recurrence.map(::JsonPrimitive))),
        )
        listOf("m_1" to "10-31", "m_2" to "11-07", "m_3" to "11-14").forEach { (id, day) ->
            google.put(id, occurrence(day))
        }
        sync.run()
        allowWriting()
        sync.run()
    }

    internal fun occurrence(day: String): Map<String, JsonElement> =
        timed("Corso", "2026-${day}T08:00:00Z", "2026-${day}T09:00:00Z") +
            mapOf(
                "recurringEventId" to JsonPrimitive("m"),
                "originalStartTime" to buildJsonObject { put("dateTime", "2026-${day}T08:00:00Z") },
            )

    /** "This and following" saved on [googleId]; returns the id the new series will have on Google. */
    internal fun changeFollowing(
        googleId: String,
        title: String,
        shiftMillis: Long = 0,
        series: String = "m",
    ): String {
        val row = occurrenceOf(googleId)
        val now = clock.millis + 1
        queries.updateFollowingLocal(title, "", "", row.id, now, row.calendar_id, series, row.start_at)
        queries.setSeriesOccurrenceFields(
            row.start_at + shiftMillis,
            row.end_at + shiftMillis,
            row.start_date,
            row.end_date,
            row.time_zone,
            row.id,
        )
        val part = { text: String -> text.lowercase().filter { it in '0'..'9' || it in 'a'..'v' } }
        return part(row.id) + "f" + part(row.google_id ?: now.toString())
    }

    internal fun recurrence(id: String): List<String> =
        (google.event(id)!!["recurrence"] as JsonArray).map { it.jsonPrimitive.content }

    internal companion object {
        const val HOUR = 3_600_000L
        const val DAY = 24 * HOUR
    }
}
