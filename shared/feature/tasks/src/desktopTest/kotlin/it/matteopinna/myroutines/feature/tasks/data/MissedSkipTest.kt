package it.matteopinna.myroutines.feature.tasks.data

import it.matteopinna.myroutines.feature.tasks.domain.MissedOccurrences
import it.matteopinna.myroutines.feature.tasks.domain.RecurrenceRule
import it.matteopinna.myroutines.feature.tasks.domain.RepeatFrequency
import it.matteopinna.myroutines.feature.tasks.domain.TaskState
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * "Si salta": a time not done by the end of its day is closed at once, even when the next one is a week away,
 * so no later plan proposes it; it can still be ticked afterwards.
 */
class MissedSkipTest : RecurrenceAndDependencyFixture() {
    @Test
    fun aWeeklyOccurrenceIsSkippedTheDayAfterAndCanStillBeTicked() =
        runTest {
            val id = create("Spesa")
            series.setRule(id, RecurrenceRule(RepeatFrequency.WEEKLY, missed = MissedOccurrences.SKIP))
            now = noonOf(MONDAY)
            maintenance.run()
            assertEquals(TaskState.TODO.name, state(id))

            now = noonOf(LocalDate(2026, 11, 24))
            maintenance.run()
            assertEquals(TaskState.CANCELLED.name, state(id))
            assertTrue(open().none { it.id == id })

            tasks.setState(id, TaskState.COMPLETED)
            assertEquals(TaskState.COMPLETED.name, state(id))
        }

    @Test
    fun anOccurrenceMovedToALaterDayIsSkippedOnlyAfterThatDay() =
        runTest {
            val id = create("Spesa")
            series.setRule(id, RecurrenceRule(RepeatFrequency.WEEKLY, missed = MissedOccurrences.SKIP))
            now = noonOf(MONDAY)
            maintenance.run()
            database.taskQueries.setPlannedDate("2026-11-26", 1L, id)

            now = noonOf(LocalDate(2026, 11, 24))
            maintenance.run()
            assertEquals(TaskState.TODO.name, state(id))

            now = noonOf(LocalDate(2026, 11, 27))
            maintenance.run()
            assertEquals(TaskState.CANCELLED.name, state(id))
        }

    private fun state(id: String) =
        database.taskQueries
            .selectById(id)
            .executeAsOne()
            .state
}
