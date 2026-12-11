package it.matteopinna.myroutines.sync.calendar

import it.matteopinna.myroutines.core.task.CalendarSeries
import it.matteopinna.myroutines.core.task.SeriesContent
import it.matteopinna.myroutines.core.task.SeriesDate
import it.matteopinna.myroutines.core.task.SeriesStretch
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

private const val CALENDAR = "calendar-owner@example.com"
private const val DAY = 24L * 60 * 60 * 1000

class GoogleCopierSeriesTest : GoogleCopierFixture() {
    private val walk = SeriesContent("Camminata", "", 540, 30, false, null, null, null)

    private fun nov(day: Int) = LocalDate(2026, 11, day)

    private fun daily(
        stretches: List<SeriesStretch> = listOf(SeriesStretch(nov(18), "a", walk)),
        occurrences: List<SeriesDate> = emptyList(),
        until: LocalDate? = null,
    ) = listOf(CalendarSeries("r1", "FREQ=DAILY", until, stretches, occurrences))

    private fun time(date: LocalDate, content: SeriesContent? = walk, removed: Boolean = false, id: String = "a") =
        SeriesDate(id, date, date, content, removed, onRule = true)

    private suspend fun start(): String {
        calendar(CALENDAR)
        enable(CALENDAR)
        series = daily()
        copier.run()
        return google.log.single().substringAfter(' ')
    }

    private fun recurrence(id: String) =
        google.events
            .getValue(CALENDAR to id)["recurrence"]!!
            .jsonArray
            .map { it.jsonPrimitive.content }

    private fun callsSince(before: Int) = google.log.drop(before).map { it.substringBefore(' ') }

    @Test
    fun aSeriesIsOneRecurringEventAndNewTimesCostNothing() =
        runTest {
            val master = start()
            assertEquals(listOf("RRULE:FREQ=DAILY"), recurrence(master))
            assertTrue(EventCopies.isCopy(master))

            series = daily(occurrences = listOf(time(nov(18)), time(nov(19), id = "b")))
            copier.run()
            clock.millis += DAY
            series = daily(listOf(SeriesStretch(nov(19), "b", walk)), listOf(time(nov(18)), time(nov(19), id = "b")))
            copier.run()

            assertEquals(1, google.log.size)
        }

    @Test
    fun onlyThisOneCostsOneCall() =
        runTest {
            val master = start()
            val moved = time(nov(20), walk.copy(minute = 600))
            series = daily(occurrences = listOf(moved))

            copier.run()
            copier.run()

            assertEquals(listOf("POST", "PATCH"), callsSince(0))
            assertTrue(google.log.last().startsWith("PATCH ${master}_20261120T"))
        }

    @Test
    fun aCompletedTimeGetsATickWithOneCallAndLosesItWhenReopened() =
        runTest {
            val master = start()
            val done = time(nov(20)).copy(done = true)
            series = daily(occurrences = listOf(done))

            copier.run()
            copier.run()

            assertEquals(listOf("POST", "PATCH"), callsSince(0))
            assertTrue(google.log.last().startsWith("PATCH ${master}_20261120T"))
            val instance =
                google.events.entries
                    .last { it.key.second.startsWith("${master}_20261120T") }
                    .value
            assertEquals("✓ Camminata", instance.getValue("summary").jsonPrimitive.content)

            series = daily(occurrences = listOf(time(nov(20))))
            copier.run()

            assertEquals(listOf("POST", "PATCH", "PATCH"), callsSince(0))
        }

    @Test
    fun aSkippedTimeIsRemovedFromTheSeries() =
        runTest {
            val master = start()
            series = daily(occurrences = listOf(time(nov(20), removed = true)))

            copier.run()

            assertTrue(google.log.last().startsWith("DELETE ${master}_20261120T"))
            assertEquals(2, google.log.size)
        }

    @Test
    fun aChangeFromTodayOnKeepsThePastWithTwoCalls() =
        runTest {
            val master = start()
            clock.millis += 3 * DAY
            val late = walk.copy(title = "Corsa")
            series = daily(listOf(SeriesStretch(nov(21), "a", late)))

            copier.run()

            assertEquals(listOf("POST", "PATCH", "POST"), callsSince(0))
            assertTrue(recurrence(master).single().startsWith("RRULE:FREQ=DAILY;UNTIL=20261120T"))
        }

    @Test
    fun thisAndTheFollowingOnALaterDaySplitsTheSeriesThere() =
        runTest {
            val master = start()
            val late = walk.copy(title = "Corsa")
            series = daily(listOf(SeriesStretch(nov(18), "a", walk), SeriesStretch(nov(25), "b", late)))

            copier.run()
            copier.run()

            assertEquals(listOf("POST", "PATCH", "POST"), callsSince(0))
            assertTrue(recurrence(master).single().startsWith("RRULE:FREQ=DAILY;UNTIL=20261124T"))
        }

    @Test
    fun aStoppedSeriesStopsYesterday() =
        runTest {
            val master = start()
            clock.millis += 3 * DAY
            series = emptyList()

            copier.run()
            copier.run()

            assertEquals(listOf("POST", "PATCH"), callsSince(0))
            assertTrue(recurrence(master).single().startsWith("RRULE:FREQ=DAILY;UNTIL=20261120T"))
        }

    @Test
    fun aChangeBeforeTheSeriesStartsCostsOneCall() =
        runTest {
            start()
            series = daily(listOf(SeriesStretch(nov(18), "a", walk.copy(title = "Corsa"))))

            copier.run()

            assertEquals(listOf("POST", "PATCH"), callsSince(0))
        }

    @Test
    fun anEventOfItsOwnGivesWayToTheSeriesWithoutUnplanningTheTask() =
        runTest {
            calendar(CALENDAR)
            enable(CALENDAR)
            plannedTask()
            copier.run()
            series = daily(occurrences = listOf(time(nov(18), id = eventId)))

            copier.run()
            copier.run()
            val gone =
                buildJsonObject {
                    put("id", googleId)
                    put("status", "cancelled")
                }
            copier.deletions.apply(CALENDAR, listOf(gone))

            assertEquals(listOf("POST", "POST", "DELETE"), callsSince(0))
            assertEquals(
                540L,
                database.taskQueries
                    .selectById(eventId)
                    .executeAsOne()
                    .planned_minute,
            )
        }

    private fun plannedTask() {
        database.taskQueries.insert(
            eventId,
            null,
            "Camminata",
            "",
            "TODO",
            0,
            0,
            null,
            0,
            "2026-11-18",
            30,
            0,
            null,
            clock.millis,
            clock.millis,
            null,
            null,
            "TARGET",
            null,
            null,
        )
        database.taskQueries.setKind("TIMED", 540, null, 0, eventId)
    }
}
