package it.matteopinna.myroutines.sync.calendar

import it.matteopinna.myroutines.core.task.CalendarSeries
import it.matteopinna.myroutines.core.task.SeriesContent
import it.matteopinna.myroutines.core.task.SeriesDate
import it.matteopinna.myroutines.core.task.SeriesStretch
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

private const val CALENDAR = "calendar-owner@example.com"

/** A repeating task of a day only is one whole-day recurring event on Google, not a task for each time. */
class GoogleCopierWholeDayTest : GoogleCopierFixture() {
    private val pills = SeriesContent("Pastiglia", "", 0, null, false, null, null, null, allDay = true)

    private fun dec(day: Int) = LocalDate(2026, 12, day)

    private fun daily(until: LocalDate? = null, occurrences: List<SeriesDate> = emptyList()) =
        listOf(CalendarSeries("r1", "FREQ=DAILY", until, listOf(SeriesStretch(dec(18), "a", pills)), occurrences))

    private fun event(): JsonObject = google.events.getValue(CALENDAR to google.log.single().substringAfter(' '))

    private suspend fun start(until: LocalDate? = null) {
        calendar(CALENDAR)
        enable(CALENDAR)
        series = daily(until)
        copier.run()
    }

    @Test
    fun aSeriesOfADayOnlyIsOneRecurringWholeDayEvent() =
        runTest {
            start()

            val body = event()
            assertEquals("2026-12-18", body["start"]!!.jsonObject["date"]!!.jsonPrimitive.content)
            assertNull(body["start"]!!.jsonObject["dateTime"])
            assertEquals("2026-12-19", body["end"]!!.jsonObject["date"]!!.jsonPrimitive.content)
            assertEquals(listOf("RRULE:FREQ=DAILY"), body["recurrence"]!!.jsonArray.map { it.jsonPrimitive.content })
        }

    @Test
    fun theEndOfAWholeDaySeriesIsADateNotAMoment() =
        runTest {
            start(until = dec(24))

            val rule =
                event()["recurrence"]!!
                    .jsonArray
                    .single()
                    .jsonPrimitive.content
            assertEquals("RRULE:FREQ=DAILY;UNTIL=20261224", rule)
        }

    @Test
    fun aCompletedTimeIsTickedOnItsOwnDayAndNothingElseIsSent() =
        runTest {
            start()
            val before = google.log.size

            series =
                daily(
                    occurrences =
                        listOf(
                            SeriesDate("a", dec(18), dec(18), pills, removed = false, onRule = true, done = true),
                        ),
                )
            copier.run()

            assertEquals(listOf("PATCH"), google.log.drop(before).map { it.substringBefore(' ') })
            assertEquals(true, google.log.last().contains("_20261218"))
        }
}
