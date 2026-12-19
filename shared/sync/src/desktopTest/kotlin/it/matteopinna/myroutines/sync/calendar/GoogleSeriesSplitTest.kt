package it.matteopinna.myroutines.sync.calendar

import it.matteopinna.myroutines.sync.remote.CloudException
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class GoogleSeriesSplitTest : GoogleSeriesSplitFixture() {
    @Test
    fun theOldSeriesEndsBeforeTheOccurrenceAndANewOneStartsThere() =
        runTest {
            weekly("RRULE:FREQ=WEEKLY;BYDAY=SA")
            val newId = changeFollowing("m_2", title = "Corso avanzato")

            val report = sync.run()

            assertEquals(1, report.uploaded)
            assertEquals(listOf("RRULE:FREQ=WEEKLY;BYDAY=SA;UNTIL=20261107T075959Z"), recurrence("m"))
            assertEquals("Corso", title("m"))
            assertEquals("Corso avanzato", title(newId))
            assertEquals("2026-11-07T08:00:00Z", start(newId))
            assertEquals(listOf("RRULE:FREQ=WEEKLY;BYDAY=SA"), recurrence(newId))
        }

    @Test
    fun aNumberOfOccurrencesIsSharedBetweenTheTwoSeries() =
        runTest {
            weekly("RRULE:FREQ=WEEKLY;COUNT=10")
            val newId = changeFollowing("m_3", title = "Corso")

            sync.run()

            assertEquals(listOf("RRULE:FREQ=WEEKLY;UNTIL=20261114T075959Z"), recurrence("m"))
            assertEquals(listOf("RRULE:FREQ=WEEKLY;COUNT=8"), recurrence(newId))
        }

    @Test
    fun excludedAndDeletedDatesFollowTheNewDayAndTime() =
        runTest {
            weekly("RRULE:FREQ=WEEKLY", "EXDATE;TZID=Europe/Rome:20261031T090000,20261121T090000")
            google.cancelOccurrence("m_5", occurrence("11-28"))
            val newId = changeFollowing("m_2", title = "Corso", shiftMillis = DAY + HOUR)

            sync.run()

            assertEquals(
                listOf(
                    "RRULE:FREQ=WEEKLY;UNTIL=20261107T075959Z",
                    "EXDATE;TZID=Europe/Rome:20261031T090000",
                ).sorted(),
                recurrence("m").sorted(),
            )
            assertEquals(
                listOf("EXDATE:20261129T090000Z", "EXDATE;TZID=Europe/Rome:20261122T100000", "RRULE:FREQ=WEEKLY"),
                recurrence(newId).sorted(),
            )
            assertEquals("2026-11-08T09:00:00Z", start(newId))
        }

    @Test
    fun theFirstOccurrenceChangesTheWholeSeries() =
        runTest {
            weekly("RRULE:FREQ=WEEKLY")
            val newId = changeFollowing("m_1", title = "Nuovo")

            sync.run()

            assertNull(google.event(newId))
            assertEquals("Nuovo", title("m"))
            assertEquals(listOf("RRULE:FREQ=WEEKLY"), recurrence("m"))
        }

    @Test
    fun aPassInterruptedHalfWayDoesNotMakeASecondSeries() =
        runTest {
            weekly("RRULE:FREQ=WEEKLY")
            val newId = changeFollowing("m_2", title = "Nuovo")
            google.failPatches = 500
            assertFailsWith<CloudException> { sync.run() }
            assertEquals("Nuovo", title(newId))
            assertEquals(listOf("RRULE:FREQ=WEEKLY"), recurrence("m"))
            google.failPatches = null

            val report = sync.run()

            assertEquals(1, report.uploaded)
            assertEquals(listOf("RRULE:FREQ=WEEKLY;UNTIL=20261107T075959Z"), recurrence("m"))
            assertEquals(listOf("RRULE:FREQ=WEEKLY"), recurrence(newId))
        }

    @Test
    fun aSecondEditBeforeTheRetryDoesNotLeaveTwoNewSeries() =
        runTest {
            weekly("RRULE:FREQ=WEEKLY")
            val newId = changeFollowing("m_2", title = "Nuovo")
            google.failPatches = 500
            assertFailsWith<CloudException> { sync.run() }
            google.failPatches = null
            clock.millis += HOUR

            assertEquals(newId, changeFollowing("m_2", title = "Nuovo 2"))
            sync.run()
            sync.run()

            assertEquals("Nuovo 2", title(newId))
            assertEquals(listOf("RRULE:FREQ=WEEKLY;UNTIL=20261107T075959Z"), recurrence("m"))
            assertTrue(queries.selectAllEventsForTest().executeAsList().none { it.title == "Nuovo" })
        }

    @Test
    fun aRefusedCutTakesTheNewSeriesBackAndKeepsTheChangeAside() =
        runTest {
            weekly("RRULE:FREQ=WEEKLY")
            val newId = changeFollowing("m_2", title = "Nuovo")
            google.failPatches = 412

            val report = sync.run()

            assertEquals(1, report.conflicts)
            assertEquals("cancelled", google.event(newId)!!["status"]!!.jsonPrimitive.content)
            assertNotNull(queries.selectAllEventsForTest().executeAsList().firstOrNull { it.conflict != null })
        }

    @Test
    fun anAllDaySeriesIsCutByDate() =
        runTest {
            google.put("d", allDay("10-31", "11-01") + ("recurrence" to rules("RRULE:FREQ=WEEKLY")))
            listOf("d_1" to ("10-31" to "11-01"), "d_2" to ("11-07" to "11-08")).forEach { (id, days) ->
                google.put(
                    id,
                    allDay(days.first, days.second) +
                        mapOf(
                            "recurringEventId" to JsonPrimitive("d"),
                            "originalStartTime" to day(days.first),
                        ),
                )
            }
            sync.run()
            allowWriting()
            val newId = changeFollowing("d_2", title = "Ferie", series = "d")

            sync.run()

            assertEquals(listOf("RRULE:FREQ=WEEKLY;UNTIL=20261106"), recurrence("d"))
            assertEquals(day("11-07"), google.event(newId)!!["start"])
            assertEquals(day("11-08"), google.event(newId)!!["end"])
        }

    private fun allDay(start: String, end: String): Map<String, JsonElement> =
        mapOf("summary" to JsonPrimitive("Festa"), "start" to day(start), "end" to day(end))

    private fun day(value: String) = buildJsonObject { put("date", "2026-$value") }

    private fun rules(rule: String) = JsonArray(listOf(JsonPrimitive(rule)))

    private fun title(id: String) = google.event(id)!!["summary"]!!.jsonPrimitive.content

    private fun start(id: String) = (google.event(id)!!["start"] as JsonObject)["dateTime"]!!.jsonPrimitive.content
}
