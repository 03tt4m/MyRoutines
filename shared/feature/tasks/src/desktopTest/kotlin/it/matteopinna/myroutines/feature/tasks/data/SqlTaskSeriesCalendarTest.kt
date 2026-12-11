package it.matteopinna.myroutines.feature.tasks.data

import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.core.rule.RuleContextProvider
import it.matteopinna.myroutines.core.task.SeriesReach
import it.matteopinna.myroutines.core.time.SystemZoneProvider
import it.matteopinna.myroutines.feature.tasks.domain.MissedOccurrences
import it.matteopinna.myroutines.feature.tasks.domain.MonthlyBy
import it.matteopinna.myroutines.feature.tasks.domain.RecurrenceRule
import it.matteopinna.myroutines.feature.tasks.domain.RepeatAnchor
import it.matteopinna.myroutines.feature.tasks.domain.RepeatFrequency
import it.matteopinna.myroutines.feature.tasks.domain.TaskDetails
import it.matteopinna.myroutines.feature.tasks.domain.TaskState
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

class SqlTaskSeriesCalendarTest : RecurrenceAndDependencyFixture() {
    private val calendar = SqlTaskSeriesCalendar(database)

    private fun dec(day: Int) = LocalDate(2026, 12, day)

    private suspend fun timed(rule: RecurrenceRule): String {
        val id = create("Camminata")
        tasks.updateDetails(id, TaskDetails(title = "Camminata", plannedDate = MONDAY))
        database.taskQueries.setKind("TIMED", 540, null, 0, id)
        series.setRule(id, rule)
        return id
    }

    private fun read() = calendar.series(MONDAY)

    @Test
    fun rulesGiveTheSameDatesInTheCalendarFormat() {
        val end = LocalDate(2027, 1, 31)

        assertEquals(
            "FREQ=WEEKLY;INTERVAL=2;BYDAY=MO,FR;WKST=MO",
            RecurrenceRule(RepeatFrequency.WEEKLY, 2, setOf(DayOfWeek.FRIDAY, DayOfWeek.MONDAY)).toRfc(MONDAY),
        )
        assertEquals(
            "FREQ=MONTHLY;BYMONTHDAY=28,29,30,31;BYSETPOS=-1",
            RecurrenceRule(RepeatFrequency.MONTHLY).toRfc(end),
        )
        assertEquals(
            "FREQ=MONTHLY;BYDAY=4MO",
            RecurrenceRule(RepeatFrequency.MONTHLY, monthlyBy = MonthlyBy.WEEKDAY).toRfc(MONDAY),
        )
        assertEquals("FREQ=YEARLY;BYMONTH=11;BYMONTHDAY=23", RecurrenceRule(RepeatFrequency.YEARLY).toRfc(MONDAY))
    }

    @Test
    fun aTimedSeriesReadsAsOneStretchWithItsEnd() =
        runTest {
            timed(RecurrenceRule(RepeatFrequency.DAILY, maxCount = 3))

            val found = read().single()

            assertEquals(
                540,
                found.stretches
                    .single()
                    .content
                    ?.minute,
            )
            assertEquals(LocalDate(2026, 11, 25), found.until)
        }

    @Test
    fun seriesCountedFromCompletionOrOnTheDeadlineAreLeftOut() =
        runTest {
            timed(RecurrenceRule(RepeatFrequency.DAILY, anchor = RepeatAnchor.COMPLETION))
            val due = create("Bolletta")
            series.setRule(due, RecurrenceRule(RepeatFrequency.MONTHLY))

            assertEquals(emptyList(), read())
        }

    @Test
    fun aMissedOccurrenceStaysOnCalendarUntickedAndCanBeCompletedLater() =
        runTest {
            val id = timed(RecurrenceRule(RepeatFrequency.DAILY, missed = MissedOccurrences.SKIP))
            val recurrenceId =
                database.taskQueries
                    .selectById(id)
                    .executeAsOne()
                    .recurrence_id!!
            now = noonOf(dec(26))
            recurrences.maintainAll(dec(26))

            val missed =
                calendar
                    .series(dec(26))
                    .single()
                    .occurrences
                    .single { it.date == MONDAY }
            assertEquals(false, missed.removed)
            assertEquals(false, missed.done)

            tasks.setState(id, TaskState.COMPLETED)

            val completed =
                calendar
                    .series(dec(26))
                    .single()
                    .occurrences
                    .single { it.date == MONDAY }
            assertEquals(true, completed.done)
            assertEquals(false, completed.removed)
            assertEquals(
                recurrenceId,
                database.taskQueries
                    .selectById(id)
                    .executeAsOne()
                    .recurrence_id,
            )
        }

    @Test
    fun anExplicitlySkippedOccurrenceStaysOnCalendarWithoutATick() =
        runTest {
            val id = timed(RecurrenceRule(RepeatFrequency.DAILY))
            series.skip(id)

            val skipped =
                calendar
                    .series(MONDAY)
                    .single()
                    .occurrences
                    .single { it.taskId == id }

            assertEquals(false, skipped.removed)
            assertEquals(false, skipped.done)
        }

    @Test
    fun onlyAChangeWithTheFollowingStartsANewStretchAndShowsAtOnce() =
        runTest {
            val id = timed(RecurrenceRule(RepeatFrequency.WEEKLY))
            val recurrence =
                database.taskQueries
                    .selectById(id)
                    .executeAsOne()
                    .recurrence_id!!
            val later = assertIs<Outcome.Success<String>>(series.createOccurrence(recurrence, dec(7))).value
            val before = series.snapshot(later)!!
            tasks.updateDetails(later, TaskDetails(title = "Corsa", plannedDate = dec(7)))
            database.taskQueries.setKind("TIMED", 540, null, 0, later)
            series.applyEdit(later, before, SeriesReach.THIS)
            assertEquals(1, read().single().stretches.size)

            series.applyEdit(later, before, SeriesReach.FOLLOWING)

            assertEquals(listOf("Camminata", "Corsa"), read().single().stretches.map { it.content?.title })
            val forecast =
                SeriesForecast(
                    database,
                    clock,
                    SystemZoneProvider,
                    object : RuleContextProvider {},
                    dispatchers,
                    SeriesStore(database, outbox, clock),
                )
            val titles = forecast.observe(dec(1), dec(14)).first().map { it.title }
            assertEquals("Corsa", titles.last())
        }
}
