package it.matteopinna.myroutines.feature.tasks.data

import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.database.SyncOperation
import it.matteopinna.myroutines.feature.tasks.domain.MissedOccurrences
import it.matteopinna.myroutines.feature.tasks.domain.MonthlyBy
import it.matteopinna.myroutines.feature.tasks.domain.RecurrenceRule
import it.matteopinna.myroutines.feature.tasks.domain.RepeatAnchor
import it.matteopinna.myroutines.feature.tasks.domain.RepeatFrequency
import it.matteopinna.myroutines.feature.tasks.domain.TaskDetails
import it.matteopinna.myroutines.feature.tasks.domain.TaskState
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

class RecurrenceSeriesRulesTest : RecurrenceAndDependencyFixture() {
    @Test
    fun completionRebasesOnlyUntouchedFutureOccurrences() =
        runTest {
            val id = create("Tagliare i capelli")
            series.setRule(
                id,
                RecurrenceRule(RepeatFrequency.DAILY, anchor = RepeatAnchor.COMPLETION, horizonDays = 5),
            )
            tasks.setState(id, TaskState.COMPLETED)
            val recurrenceId =
                database.taskQueries
                    .selectById(id)
                    .executeAsOne()
                    .recurrence_id!!
            val initial = database.taskQueries.selectOccurrences(recurrenceId).executeAsList()
            val edited = initial.single { it.occurrence_date == "2026-11-26" }
            val replacedIds =
                initial
                    .filter { it.occurrence_date == "2026-11-27" || it.occurrence_date == "2026-11-28" }
                    .map { it.id }

            assertIs<Outcome.Success<Unit>>(
                tasks.updateDetails(
                    edited.id,
                    TaskDetails(title = "Taglio ritoccato", dueDate = LocalDate(2026, 12, 1)),
                ),
            )
            now = noonOf(LocalDate(2026, 11, 25))
            val nov24 = initial.single { it.occurrence_date == "2026-11-24" }
            tasks.setState(nov24.id, TaskState.COMPLETED)

            val active = database.taskQueries.selectOccurrences(recurrenceId).executeAsList()
            assertTrue(
                replacedIds.all {
                    database.taskQueries
                        .selectById(it)
                        .executeAsOne()
                        .deleted_at != null
                },
            )
            val pending = database.syncOutboxQueries.selectSendable(10_000L).executeAsList()
            assertTrue(
                replacedIds.all { id ->
                    pending.any { it.entity_id == id && it.operation == SyncOperation.DELETE.name }
                },
            )
            assertEquals(
                (23..30).map { LocalDate(2026, 11, it) },
                active.mapNotNull { it.occurrence_date?.let(LocalDate::parse) }.sorted(),
            )
            assertEquals(active.size, active.map { it.occurrence_date }.distinct().size)
            assertEquals(
                2L,
                database.taskQueries
                    .selectById(edited.id)
                    .executeAsOne()
                    .version,
            )
            assertEquals("Taglio ritoccato", tasks.observeTask(edited.id).first()?.title)
            assertEquals(LocalDate(2026, 12, 1), tasks.observeTask(edited.id).first()?.dueDate)
            val row = database.taskRecurrenceQueries.selectById(recurrenceId).executeAsOne()
            assertEquals(8L, row.generated)
            assertEquals("2026-12-01", row.next_date)
        }

    @Test
    fun completionHorizonRebasePreservesMaxCount() =
        runTest {
            val id = create("Tagliare i capelli")
            series.setRule(
                id,
                RecurrenceRule(
                    RepeatFrequency.DAILY,
                    anchor = RepeatAnchor.COMPLETION,
                    horizonDays = 5,
                    maxCount = 3,
                ),
            )
            tasks.setState(id, TaskState.COMPLETED)
            val recurrenceId =
                database.taskQueries
                    .selectById(id)
                    .executeAsOne()
                    .recurrence_id!!
            val first = open().single { it.dueDate == LocalDate(2026, 11, 24) }
            val oldNext = open().single { it.dueDate == LocalDate(2026, 11, 25) }

            tasks.setState(first.id, TaskState.COMPLETED)

            val row = database.taskRecurrenceQueries.selectById(recurrenceId).executeAsOne()
            val active = database.taskQueries.selectOccurrences(recurrenceId).executeAsList()
            assertEquals(3L, row.generated)
            assertNull(row.next_date)
            assertTrue(
                database.taskQueries
                    .selectById(oldNext.id)
                    .executeAsOne()
                    .deleted_at != null,
            )
            assertEquals(
                listOf(LocalDate(2026, 11, 23), LocalDate(2026, 11, 24), LocalDate(2026, 11, 25)),
                active.mapNotNull { it.occurrence_date?.let(LocalDate::parse) }.sorted(),
            )
            assertEquals(1, open().size)
            assertEquals(LocalDate(2026, 11, 25), open().single().dueDate)
        }

    @Test
    fun missedOccurrencesAreSkippedWhenTheSeriesSaysSo() =
        runTest {
            val id = create("Stretching")
            series.setRule(id, RecurrenceRule(RepeatFrequency.DAILY, missed = MissedOccurrences.SKIP))
            now = noonOf(LocalDate(2026, 11, 26))
            maintenance.run()

            assertEquals(listOf(LocalDate(2026, 11, 26)), open().map { it.dueDate })
            val first = database.taskQueries.selectById(id).executeAsOne()
            assertEquals(TaskState.CANCELLED.name, first.state)
            val reasons =
                database.taskStateChangeQueries
                    .selectForTask(id)
                    .executeAsList()
                    .map { it.reason }
            assertEquals(TaskRecurrences.REASON_MISSED, reasons.last())
        }

    @Test
    fun keptMissedOccurrencesStayOpen() =
        runTest {
            val id = create("Vitamine")
            series.setRule(id, RecurrenceRule(RepeatFrequency.DAILY))
            now = noonOf(LocalDate(2026, 11, 25))
            maintenance.run()
            assertEquals(3, open().size)
        }

    @Test
    fun countLimitAndSkipEndTheSeries() =
        runTest {
            val id = create("Rata")
            series.setRule(id, RecurrenceRule(RepeatFrequency.MONTHLY, maxCount = 2))
            series.skip(id)
            val second = open().single()
            assertEquals(LocalDate(2026, 12, 23), second.dueDate)
            tasks.setState(second.id, TaskState.COMPLETED)
            assertTrue(open().isEmpty())
            val reasons =
                database.taskStateChangeQueries
                    .selectForTask(id)
                    .executeAsList()
                    .map { it.reason }
            assertEquals(TaskRecurrences.REASON_SKIPPED, reasons.last())
        }

    @Test
    fun monthlyWeekdayRuleIsStoredAndFollowed() =
        runTest {
            // Created on Monday 23 November 2026, the fourth Monday of the month.
            val id = create("Riunione")
            series.setRule(id, RecurrenceRule(RepeatFrequency.MONTHLY, monthlyBy = MonthlyBy.WEEKDAY))
            assertEquals(MonthlyBy.WEEKDAY, series.observeRule(id).first()?.monthlyBy)
            series.skip(id)
            assertEquals(LocalDate(2026, 12, 28), open().single().dueDate)
        }
}
