package it.matteopinna.myroutines.feature.tasks.data

import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.core.rule.RuleContextProvider
import it.matteopinna.myroutines.core.task.ForecastTask
import it.matteopinna.myroutines.core.task.SeriesReach
import it.matteopinna.myroutines.core.time.SystemZoneProvider
import it.matteopinna.myroutines.feature.tasks.domain.RecurrenceRule
import it.matteopinna.myroutines.feature.tasks.domain.RepeatFrequency
import it.matteopinna.myroutines.feature.tasks.domain.TaskDetails
import it.matteopinna.myroutines.feature.tasks.domain.TaskState
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.plus
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

class SeriesForecastTest : RecurrenceAndDependencyFixture() {
    private val forecast =
        SeriesForecast(
            database,
            clock,
            SystemZoneProvider,
            object : RuleContextProvider {},
            dispatchers,
            SeriesStore(database, outbox, clock),
        )

    private val halfYear = MONDAY.plus(6, DateTimeUnit.MONTH)

    private suspend fun coming(from: LocalDate = MONDAY, to: LocalDate = halfYear): List<ForecastTask> =
        forecast.observe(from, to).first()

    private suspend fun repeating(rule: RecurrenceRule, due: LocalDate = MONDAY): String {
        val id = create("Annaffiare", due = due)
        series.setRule(id, rule)
        return id
    }

    private fun rows() =
        database.taskQueries
            .selectDated(
                from = "2000-01-01",
                to = "2100-01-01",
                today = "2000-01-01",
            ).executeAsList()

    @Test
    fun sixMonthsOfAWeeklyTaskAreShownWithoutWritingAnything() =
        runTest {
            repeating(RecurrenceRule(RepeatFrequency.WEEKLY))
            val rowsBefore = rows().size
            val queuedBefore = database.syncOutboxQueries.selectSendable(10_000L).executeAsList()

            val found = coming()

            assertEquals((1..25).map { MONDAY.plus(it * 7, DateTimeUnit.DAY) }, found.map { it.day })
            assertTrue(found.all { it.title == "Annaffiare" && !it.planned })
            assertEquals(rowsBefore, rows().size)
            assertEquals(queuedBefore, database.syncOutboxQueries.selectSendable(10_000L).executeAsList())
        }

    @Test
    fun anyLaterPeriodIsWorkedOutAndThePastIsEmpty() =
        runTest {
            repeating(RecurrenceRule(RepeatFrequency.DAILY))
            val far = LocalDate(2029, 3, 24)

            // Around the change to summer time: one day each, none skipped or doubled.
            val days = coming(far, far.plus(3, DateTimeUnit.DAY)).map { it.day }

            assertEquals((24..27).map { LocalDate(2029, 3, it) }, days)
            assertEquals(emptyList(), coming(LocalDate(2026, 10, 1), LocalDate(2026, 10, 31)))
        }

    @Test
    fun theEndDateAndTheNumberOfTimesAreRespected() =
        runTest {
            repeating(RecurrenceRule(RepeatFrequency.DAILY, until = MONDAY.plus(2, DateTimeUnit.DAY)))
            repeating(RecurrenceRule(RepeatFrequency.WEEKLY, maxCount = 3))

            val found = coming().groupBy { it.recurrenceId }.values.map { list -> list.map { it.day } }

            assertEquals(
                setOf(
                    listOf(LocalDate(2026, 11, 24), LocalDate(2026, 11, 25)),
                    listOf(LocalDate(2026, 11, 30), LocalDate(2026, 12, 7)),
                ),
                found.toSet(),
            )
        }

    @Test
    fun aRepetitionAlreadyCreatedIsNotShownTwice() =
        runTest {
            val id = repeating(RecurrenceRule(RepeatFrequency.DAILY, horizonDays = 3))
            tasks.setState(id, TaskState.COMPLETED)

            val days = coming(to = MONDAY.plus(6, DateTimeUnit.DAY)).map { it.day }

            assertEquals((27..29).map { LocalDate(2026, 11, it) }, days)
        }

    @Test
    fun missedDaysOfAForgottenSeriesAreNotShown() =
        runTest {
            repeating(RecurrenceRule(RepeatFrequency.DAILY))
            now = noonOf(LocalDate(2026, 12, 11))

            val days = coming(to = LocalDate(2026, 12, 13)).map { it.day }

            assertEquals((11..13).map { LocalDate(2026, 12, it) }, days)
        }

    @Test
    fun aStoppedSeriesHasNone() =
        runTest {
            val stopped = repeating(RecurrenceRule(RepeatFrequency.DAILY))
            series.stop(stopped)

            assertEquals(emptyList(), coming())
        }

    @Test
    fun aSeriesPlannedForTomorrowIsNotShownTwiceTomorrow() =
        runTest {
            val tomorrow = MONDAY.plus(1, DateTimeUnit.DAY)
            val id =
                assertIs<Outcome.Success<String>>(
                    tasks.create(TaskDetails(title = "Corsa", plannedDate = tomorrow, plannedMinute = 600)),
                ).value
            series.setRule(id, RecurrenceRule(RepeatFrequency.DAILY, maxCount = 6))

            val days = coming().map { it.day }

            assertEquals((2..6).map { tomorrow.plus(it - 1, DateTimeUnit.DAY) }, days)
        }

    @Test
    fun movingTheOnlyOccurrenceJustAfterRepeatingItMovesTheStartToo() =
        runTest {
            val id =
                assertIs<Outcome.Success<String>>(
                    tasks.create(TaskDetails(title = "Antibiotico", plannedDate = MONDAY, plannedMinute = 540)),
                ).value
            series.setRule(id, RecurrenceRule(RepeatFrequency.DAILY, until = MONDAY.plus(6, DateTimeUnit.DAY)))
            val tomorrow = MONDAY.plus(1, DateTimeUnit.DAY)
            database.taskQueries.setPlannedDate(tomorrow.toString(), clock.now().toEpochMilliseconds(), id)

            series.moveDays(id, MONDAY, null, SeriesReach.THIS)

            // Tomorrow is the first one, so the next days are the ones after it, none twice.
            assertEquals((2..6).map { MONDAY.plus(it, DateTimeUnit.DAY) }, coming().map { it.day })
        }
}
