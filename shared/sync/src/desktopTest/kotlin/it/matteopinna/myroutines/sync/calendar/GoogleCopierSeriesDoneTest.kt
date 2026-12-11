package it.matteopinna.myroutines.sync.calendar

import it.matteopinna.myroutines.core.task.CalendarSeries
import it.matteopinna.myroutines.core.task.SeriesContent
import it.matteopinna.myroutines.core.task.SeriesDate
import it.matteopinna.myroutines.core.task.SeriesStretch
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.serialization.json.jsonPrimitive
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

private const val CALENDAR = "calendar-owner@example.com"

class GoogleCopierSeriesDoneTest : GoogleCopierFixture() {
    private val walk = SeriesContent("Camminata", "", 540, 30, false, null, null, null)

    private fun nov(day: Int) = LocalDate(2026, 11, day)

    private fun daily(occurrences: List<SeriesDate>) =
        listOf(CalendarSeries("r1", "FREQ=DAILY", null, listOf(SeriesStretch(nov(18), "a", walk)), occurrences))

    private fun time(date: LocalDate) = SeriesDate("a", date, date, walk, removed = false, onRule = true)

    private suspend fun start(): String {
        calendar(CALENDAR)
        enable(CALENDAR)
        series = daily(emptyList())
        copier.run()
        return google.log.single().substringAfter(' ')
    }

    private fun callsSince(before: Int) = google.log.drop(before).map { it.substringBefore(' ') }

    @Test
    fun aCompletedTimeGetsATickWithOneCallAndLosesItWhenReopened() =
        runTest {
            val master = start()
            val done = time(nov(20)).copy(done = true)
            series = daily(listOf(done))

            copier.run()
            copier.run()

            assertEquals(listOf("POST", "PATCH"), callsSince(0))
            assertTrue(google.log.last().startsWith("PATCH ${master}_20261120T"))
            val instance =
                google.events.entries
                    .last { it.key.second.startsWith("${master}_20261120T") }
                    .value
            assertEquals("✓ Camminata", instance.getValue("summary").jsonPrimitive.content)

            series = daily(listOf(time(nov(20))))
            copier.run()

            assertEquals(listOf("POST", "PATCH", "PATCH"), callsSince(0))
        }
}
