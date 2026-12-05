package it.matteopinna.myroutines.sync.calendar

import kotlinx.coroutines.test.runTest
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.plus
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class GoogleWritePermissionSyncTest : GoogleCalendarSyncFixture() {
    @Test
    fun movingAnAllDaySeriesKeepsItsDuration() =
        runTest {
            fun allDay(date: String, recurring: String? = null) =
                buildJsonObject {
                    put("summary", "Ferie")
                    put("start", buildJsonObject { put("date", date) })
                    put(
                        "end",
                        buildJsonObject { put("date", LocalDate.parse(date).plus(2, DateTimeUnit.DAY).toString()) },
                    )
                    recurring?.let { put("recurringEventId", it) }
                }
            val dailyRule = JsonArray(listOf(JsonPrimitive("RRULE:FREQ=DAILY")))
            google.put(
                "m",
                allDay("2026-11-28") + mapOf("recurrence" to dailyRule),
            )
            google.put("m_1", allDay("2026-11-28", "m"))
            google.put("m_2", allDay("2026-11-29", "m"))
            sync.run()
            allowWriting()
            sync.run()
            val second = occurrenceOf("m_2")
            val shift = 2 * 24 * 60 * 60 * 1_000L
            queries.updateSeriesLocal("Ferie", "", "", second.id, clock.millis + 1, second.calendar_id, "m")
            queries.setSeriesOccurrenceFields(
                second.start_at + shift,
                second.end_at + shift,
                "2026-12-01",
                "2026-12-03",
                null,
                second.id,
            )

            val report = sync.run()

            assertEquals(1, report.uploaded)
            val master = assertNotNull(google.event("m"))
            assertEquals("2026-11-30", (master["start"] as JsonObject)["date"]!!.jsonPrimitive.content)
            assertEquals("2026-12-02", (master["end"] as JsonObject)["date"]!!.jsonPrimitive.content)
        }

    @Test
    fun seriesRuleIsReadForWritableCalendarsAndANewRuleKeepsTheDaysTakenOut() =
        runTest {
            val excluded = "EXDATE;TZID=Europe/Rome:20261205T110000"
            google.put(
                "m",
                timed("Corso", "2026-11-28T10:00:00Z", "2026-11-28T11:00:00Z") +
                    mapOf(
                        "recurrence" to
                            JsonArray(listOf(JsonPrimitive("RRULE:FREQ=WEEKLY;BYDAY=SA"), JsonPrimitive(excluded))),
                    ),
            )
            google.put(
                "m_1",
                timed("Corso", "2026-11-28T10:00:00Z", "2026-11-28T11:00:00Z") +
                    mapOf("recurringEventId" to JsonPrimitive("m")),
            )
            sync.run()
            // Read only once the app may write to the calendar.
            assertNull(occurrenceOf("m_1").series_rule)
            allowWriting()
            sync.run()
            val occurrence = occurrenceOf("m_1")
            assertEquals("RRULE:FREQ=WEEKLY;BYDAY=SA", occurrence.series_rule)

            queries.updateSeriesLocal("Corso", "", "", occurrence.id, clock.millis + 1, occurrence.calendar_id, "m")
            queries.setPendingRule("RRULE:FREQ=WEEKLY;BYDAY=SA,SU", occurrence.id)
            val report = sync.run()

            assertEquals(1, report.uploaded)
            val recurrence = (google.event("m")!!["recurrence"] as JsonArray).map { it.jsonPrimitive.content }
            assertEquals(listOf(excluded, "RRULE:FREQ=WEEKLY;BYDAY=SA,SU"), recurrence)
            val after = occurrenceOf("m_1")
            assertNull(after.pending)
            assertNull(after.pending_rule)
            // The full download after the change reads the new rule back.
            assertEquals("RRULE:FREQ=WEEKLY;BYDAY=SA,SU", after.series_rule)
        }

    @Test
    fun localDeleteIsSentAndTheRowGoes() =
        runTest {
            google.put("a", timed("Dentista", "2026-11-28T10:00:00Z", "2026-11-28T11:00:00Z"))
            sync.run()
            allowWriting()
            val row = assertNotNull(eventByTitle("Dentista"))
            queries.setPending("DELETE", clock.millis, row.id)

            sync.run()

            assertNull(eventByTitle("Dentista"))
            assertEquals("cancelled", google.event("a")!!["status"]!!.jsonPrimitive.content)
        }

    @Test
    fun readOnlyCalendarKeepsItsChangesWaiting() =
        runTest {
            google.put("a", timed("Dentista", "2026-11-28T10:00:00Z", "2026-11-28T11:00:00Z"))
            sync.run()
            val calendar = queries.selectCalendars().executeAsList().first { it.is_primary == 1L }
            queries.setCalendarOptions(1, 0, 1, "FULL", clock.millis, calendar.id)
            val row = assertNotNull(eventByTitle("Dentista"))
            queries.setPending("DELETE", clock.millis, row.id)

            sync.run()

            assertEquals("confirmed", google.event("a")!!["status"]!!.jsonPrimitive.content)
            assertEquals("DELETE", queries.selectGoogleEvent(row.id).executeAsOne().pending)
        }
}
