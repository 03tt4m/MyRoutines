package it.matteopinna.myroutines.sync.calendar

import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class GoogleSeriesSyncTest : GoogleCalendarSyncFixture() {
    @Test
    fun refusedMoveGoesBackAndIsSetAside() =
        runTest {
            google.addCalendar("work@group", "Lavoro", "writer")
            google.put("a", timed("Dentista", "2026-11-28T10:00:00Z", "2026-11-28T11:00:00Z"))
            sync.run()
            allowWriting()
            val work = calendarId("work@group")
            queries.setCalendarOptions(0, 1, 1, "FULL", clock.millis, work)
            val row = assertNotNull(eventByTitle("Dentista"))
            queries.moveLocal(work, clock.millis + 1, row.id)
            google.refuseMoves = true

            val report = sync.run()

            assertEquals(1, report.conflicts)
            val after = assertNotNull(queries.selectGoogleEvent(row.id).executeAsOneOrNull())
            assertEquals(primaryId(), after.calendar_id)
            assertNull(after.moved_from_calendar_id)
            assertNotNull(after.conflict)
        }

    @Test
    fun seriesChangeGoesToTheSeriesAndShowsOnTheOtherOccurrences() =
        runTest {
            google.put("m", timed("Corso", "2026-11-28T10:00:00Z", "2026-11-28T11:00:00Z"))
            val occurrence = { day: String ->
                timed("Corso", "2026-11-${day}T10:00:00Z", "2026-11-${day}T11:00:00Z") +
                    mapOf("recurringEventId" to JsonPrimitive("m"))
            }
            google.put("m_1", occurrence("28"))
            google.put("m_2", occurrence("29"))
            sync.run()
            allowWriting()
            val first = queries.selectAllEventsForTest().executeAsList().first { it.google_id == "m_1" }

            queries.updateSeriesLocal(
                "Corso di inglese",
                "Aula 3",
                "",
                first.id,
                clock.millis + 1,
                first.calendar_id,
                "m",
            )
            val other = queries.selectAllEventsForTest().executeAsList().first { it.google_id == "m_2" }
            assertEquals("Corso di inglese", other.title)
            assertNull(other.pending)

            val report = sync.run()

            assertEquals(1, report.uploaded)
            assertEquals("Corso di inglese", google.event("m")!!["summary"]!!.jsonPrimitive.content)
            assertEquals("Corso", google.event("m_1")!!["summary"]!!.jsonPrimitive.content)
            val after = assertNotNull(queries.selectGoogleEvent(first.id).executeAsOneOrNull())
            assertNull(after.pending)
        }

    @Test
    fun seriesTimesMoveTheWholeSeriesOnItsOwnDays() =
        runTest {
            google.put("m", timed("Corso", "2026-11-28T10:00:00Z", "2026-11-28T11:00:00Z"))
            val occurrence = { day: String ->
                timed("Corso", "2026-11-${day}T10:00:00Z", "2026-11-${day}T11:00:00Z") +
                    mapOf("recurringEventId" to JsonPrimitive("m"))
            }
            google.put("m_1", occurrence("28"))
            google.put("m_2", occurrence("29"))
            sync.run()
            allowWriting()
            val rows = queries.selectAllEventsForTest().executeAsList()
            val hour = 3_600_000L

            // The occurrence of the 29th moves to 11:30-13:00 for the whole series.
            val second = rows.first { it.google_id == "m_2" }
            queries.updateSeriesLocal("Corso", "", "", second.id, clock.millis + 1, second.calendar_id, "m")
            queries.setSeriesOccurrenceFields(
                second.start_at + hour + hour / 2,
                second.start_at + 3 * hour,
                null,
                null,
                second.time_zone,
                second.id,
            )
            val report = sync.run()

            assertEquals(1, report.uploaded)
            val master = google.event("m")!!
            // Same first day, new time of day and length.
            assertEquals(
                "2026-11-28T11:30:00Z",
                (master["start"] as JsonObject)["dateTime"]!!.jsonPrimitive.content,
            )
            assertEquals("2026-11-28T13:00:00Z", (master["end"] as JsonObject)["dateTime"]!!.jsonPrimitive.content)
        }

    @Test
    fun movingAnOccurrenceDateMovesTheWholeSeriesAndItsWeeklyRule() =
        runTest {
            val excluded = "EXDATE;TZID=Europe/Rome:20261031T090000"
            val excludedUtc = "EXDATE:20261024T070000Z"
            google.put(
                "m",
                timed("Corso", "2026-10-24T07:00:00Z", "2026-10-24T08:00:00Z", "Europe/Rome") +
                    mapOf(
                        "recurrence" to
                            JsonArray(
                                listOf(
                                    JsonPrimitive("RRULE:FREQ=WEEKLY;BYDAY=SA"),
                                    JsonPrimitive(excluded),
                                    JsonPrimitive(excludedUtc),
                                ),
                            ),
                    ),
            )
            google.put(
                "m_1",
                timed("Corso", "2026-10-24T07:00:00Z", "2026-10-24T08:00:00Z") +
                    mapOf("recurringEventId" to JsonPrimitive("m")),
            )
            google.put(
                "m_2",
                timed("Corso", "2026-10-31T08:00:00Z", "2026-10-31T09:00:00Z") +
                    mapOf("recurringEventId" to JsonPrimitive("m")),
            )
            sync.run()
            allowWriting()
            sync.run()
            val second = occurrenceOf("m_2")
            val day = 24 * 60 * 60 * 1_000L
            queries.updateSeriesLocal("Corso", "", "", second.id, clock.millis + 1, second.calendar_id, "m")
            queries.setSeriesOccurrenceFields(
                second.start_at + day,
                second.end_at + day,
                null,
                null,
                second.time_zone,
                second.id,
            )
            queries.setPendingRule("RRULE:FREQ=WEEKLY;BYDAY=SU", second.id)

            val report = sync.run()

            assertEquals(1, report.uploaded)
            val master = assertNotNull(google.event("m"))
            assertEquals("2026-10-25T08:00:00Z", (master["start"] as JsonObject)["dateTime"]!!.jsonPrimitive.content)
            assertEquals("2026-10-25T09:00:00Z", (master["end"] as JsonObject)["dateTime"]!!.jsonPrimitive.content)
            assertEquals(
                listOf(
                    "EXDATE;TZID=Europe/Rome:20261101T090000",
                    "EXDATE:20261025T080000Z",
                    "RRULE:FREQ=WEEKLY;BYDAY=SU",
                ),
                (master["recurrence"] as JsonArray).map { it.jsonPrimitive.content },
            )
        }
}
