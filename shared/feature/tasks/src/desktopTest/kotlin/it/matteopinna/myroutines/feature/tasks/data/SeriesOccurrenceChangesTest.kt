package it.matteopinna.myroutines.feature.tasks.data

import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.core.rule.RuleContextProvider
import it.matteopinna.myroutines.core.task.SeriesReach
import it.matteopinna.myroutines.core.time.SystemZoneProvider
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

class SeriesOccurrenceChangesTest : RecurrenceAndDependencyFixture() {
    private val forecast =
        SeriesForecast(
            database,
            clock,
            SystemZoneProvider,
            object : RuleContextProvider {},
            dispatchers,
            SeriesStore(database, outbox, clock),
        )

    private fun nov(day: Int) = LocalDate(2026, 11, day)

    private fun dec(day: Int) = LocalDate(2026, 12, day)

    private suspend fun coming(to: LocalDate = dec(21)) = forecast.observe(MONDAY, to).first().map { it.day }

    private suspend fun weekly(anchor: RepeatAnchor = RepeatAnchor.SCHEDULE): String {
        val id = create("Palestra")
        series.setRule(id, RecurrenceRule(RepeatFrequency.WEEKLY, anchor = anchor))
        return id
    }

    private fun seriesOf(id: String) =
        database.taskQueries
            .selectById(id)
            .executeAsOne()
            .recurrence_id!!

    private fun dates(id: String) =
        database.taskQueries
            .selectOccurrences(seriesOf(id))
            .executeAsList()
            .filter { TaskState.fromStorage(it.state).isOpen }
            .map { it.occurrence_date }

    private suspend fun ahead(id: String, day: LocalDate): String =
        assertIs<Outcome.Success<String>>(series.createOccurrence(seriesOf(id), day)).value

    @Test
    fun aFutureOneBecomesATaskOnItsOwnOnlyOnce() =
        runTest {
            val id = weekly()

            val first = ahead(id, dec(7))
            val again = ahead(id, dec(7))
            tasks.updateDetails(first, TaskDetails(title = "Piscina", dueDate = dec(7)))

            assertEquals(first, again)
            assertEquals("Palestra", tasks.observeTask(id).first()?.title)
            assertEquals(listOf(nov(30), dec(14), dec(21)), coming())
        }

    @Test
    fun theDaysBeforeOneMadeAheadAreStillCreatedAndCarryTheSeries() =
        runTest {
            val id = weekly()
            val first = ahead(id, dec(7))
            val before = series.snapshot(first)!!
            tasks.updateDetails(first, TaskDetails(title = "Piscina", dueDate = dec(7)))
            series.applyEdit(first, before, SeriesReach.THIS)

            tasks.setState(id, TaskState.COMPLETED)

            assertEquals(listOf("2026-11-30", "2026-12-07"), dates(id))
            val next = tasks.observeTopLevel().first().single { it.dueDate == nov(30) }
            assertEquals("Palestra", next.title)
        }

    @Test
    fun deletingOnlyOneDoesNotMakeItComeBack() =
        runTest {
            val id = weekly()
            val first = ahead(id, dec(7))

            series.delete(first, SeriesReach.THIS)

            assertEquals(listOf(nov(30), dec(14), dec(21)), coming())
            assertEquals(listOf("2026-11-23"), dates(id))
        }

    @Test
    fun deletingTheFollowingEndsTheSeriesTheDayBefore() =
        runTest {
            val id = weekly()
            val first = ahead(id, dec(7))

            series.delete(first, SeriesReach.FOLLOWING)

            assertEquals(listOf(nov(30)), coming())
            assertEquals(listOf("2026-11-23"), dates(id))
        }

    @Test
    fun deletingAllLeavesNothingToCome() =
        runTest {
            val id = weekly()
            val first = ahead(id, dec(7))

            series.delete(first, SeriesReach.ALL)

            assertEquals(emptyList(), coming())
        }

    @Test
    fun movingOnlyOneLeavesTheOthersWhereTheyAre() =
        runTest {
            val id = weekly()
            val first = ahead(id, dec(7))
            tasks.updateDetails(first, TaskDetails(title = "Palestra", dueDate = dec(9)))

            series.moveDays(first, null, dec(7), SeriesReach.THIS)

            assertEquals(listOf(nov(30), dec(14), dec(21)), coming())
        }

    @Test
    fun movingWithTheFollowingChangesTheDayOfTheSeriesAndCanBeUndone() =
        runTest {
            val id = weekly()
            series.setRule(id, RecurrenceRule(RepeatFrequency.WEEKLY, days = setOf(DayOfWeek.MONDAY)))
            val before = series.capture(id)!!
            tasks.updateDetails(id, TaskDetails(title = "Palestra", dueDate = nov(25)))

            series.moveDays(id, null, MONDAY, SeriesReach.FOLLOWING)

            assertEquals(listOf(dec(2), dec(9), dec(16)), coming())

            series.restore(before)

            assertEquals(listOf(nov(30), dec(7), dec(14), dec(21)), coming())
            assertEquals(listOf("2026-11-23"), dates(id))
        }

    @Test
    fun aSeriesCountedFromCompletionForeseesTheComingOnesToo() =
        runTest {
            val id = weekly(RepeatAnchor.COMPLETION)
            assertEquals(listOf(nov(30), dec(7), dec(14), dec(21)), coming())

            ahead(id, dec(14))
            tasks.setState(id, TaskState.COMPLETED)

            assertEquals(listOf("2026-11-30", "2026-12-14"), dates(id))
        }
}
