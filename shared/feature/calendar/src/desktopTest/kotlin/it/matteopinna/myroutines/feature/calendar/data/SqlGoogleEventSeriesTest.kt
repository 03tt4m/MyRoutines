package it.matteopinna.myroutines.feature.calendar.data

import it.matteopinna.myroutines.core.project.ProjectCalendarEventReference
import it.matteopinna.myroutines.feature.calendar.domain.Frequency
import it.matteopinna.myroutines.feature.calendar.domain.Recurrence
import it.matteopinna.myroutines.feature.calendar.domain.withSeriesStart
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.toInstant
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class SqlGoogleEventSeriesTest : SqlGoogleEventRepositoryFixture() {
    @Test
    fun movingATimedSeriesPreservesItsWallClockAcrossDaylightSaving() =
        runTest {
            calendar("work")
            val firstDay = LocalDate(2026, 10, 24)
            val secondDay = LocalDate(2026, 10, 31)

            fun at(date: LocalDate) =
                kotlinx.datetime
                    .LocalDateTime(date, LocalTime(9, 0))
                    .toInstant(rome)
                    .toEpochMilliseconds()
            remote("a", "work", "Corso", at(firstDay), at(firstDay) + 3_600_000L, recurringId = "m")
            remote("b", "work", "Corso", at(secondDay), at(secondDay) + 3_600_000L, recurringId = "m")
            queries.setSeriesRule("RRULE:FREQ=WEEKLY;BYDAY=SA", "work", "m")
            val selected = repository.observe("b").first()!!
            val movedDate = LocalDate(2026, 11, 1)

            repository.updateSeries("b", selected.event.withSeriesStart(movedDate, selected.event.startTime))

            val first = queries.selectGoogleEvent("a").executeAsOne()
            val moved = queries.selectGoogleEvent("b").executeAsOne()
            assertEquals(at(LocalDate(2026, 10, 25)), first.start_at)
            assertEquals(at(movedDate), moved.start_at)
            assertEquals("RRULE:FREQ=WEEKLY;BYDAY=SU", moved.pending_rule)
        }

    @Test
    fun aChangeFromOneOccurrenceOnLeavesTheEarlierOnes() =
        runTest {
            calendar("work")
            remote("a", "work", "Corso", at(9), at(10), recurringId = "m")
            remote("b", "work", "Corso", at(11), at(12), recurringId = "m")
            remote("c", "work", "Corso", at(14), at(15), recurringId = "m")
            val selected = repository.observe("b").first()!!

            repository.updateSeries("b", selected.event.copy(title = "Corso avanzato"), following = true)

            val rows = listOf("a", "b", "c").map { queries.selectGoogleEvent(it).executeAsOne() }
            assertEquals(listOf("Corso", "Corso avanzato", "Corso avanzato"), rows.map { it.title })
            assertEquals(listOf(null, "UPDATE", null), rows.map { it.pending })
            assertEquals(listOf(0L, 2L, 0L), rows.map { it.series })
        }

    @Test
    fun importedGoogleEventsExposeStableProjectReferences() =
        runTest {
            calendar("work")
            remote("a", "work", "Riunione", at(9), at(10))

            val event = repository.observe("a").first()!!
            val item = repository.observeItems(day, day, rome).first().single()
            val reference = ProjectCalendarEventReference.google("g-work", "g-a")

            assertEquals(reference, event.projectReference)
            assertEquals(reference, item.projectReference)
        }

    @Test
    fun unchangedOrUnknownRulesStayWithGoogle() =
        runTest {
            calendar("work")
            remote("a", "work", "Corso", at(9), at(10), recurringId = "m")
            remote("c", "work", "Turno", at(11), at(12), recurringId = "n")
            queries.setSeriesRule("RRULE:FREQ=WEEKLY;BYDAY=TU", "work", "m")
            queries.setSeriesRule("RRULE:FREQ=WEEKLY;COUNT=5", "work", "n")

            val known = repository.observe("a").first()!!
            repository.updateSeries("a", known.event.copy(title = "Corso di inglese"))
            assertNull(queries.selectGoogleEvent("a").executeAsOne().pending_rule)

            val counted = repository.observe("c").first()!!
            assertEquals(
                Recurrence(Frequency.WEEKLY, days = setOf(DayOfWeek.TUESDAY), count = 5),
                counted.seriesRecurrence,
            )
            repository.updateSeries("c", counted.event.copy(title = "Turno lungo"))
            assertNull(queries.selectGoogleEvent("c").executeAsOne().pending_rule)

            // A change for this occurrence alone drops a rule chosen for the series.
            queries.setPendingRule("RRULE:FREQ=DAILY", "a")
            repository.update("a", known.event)
            assertNull(queries.selectGoogleEvent("a").executeAsOne().pending_rule)
        }
}
