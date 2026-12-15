package it.matteopinna.myroutines.feature.tasks.data

import it.matteopinna.myroutines.feature.tasks.domain.MissedOccurrences
import it.matteopinna.myroutines.feature.tasks.domain.RecurrenceRule
import it.matteopinna.myroutines.feature.tasks.domain.RepeatFrequency
import it.matteopinna.myroutines.feature.tasks.domain.TaskState
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals

/** A series that skips missed occurrences leaves yesterday's open for a day: 23:45 can be ticked at 00:02. */
class MissedGraceDayTest : RecurrenceAndDependencyFixture() {
    @Test
    fun yesterdaysOccurrenceStaysOpenForADayThenIsSkipped() =
        runTest {
            val id = create("Diario")
            series.setRule(id, RecurrenceRule(RepeatFrequency.DAILY, missed = MissedOccurrences.SKIP))
            now = noonOf(LocalDate(2026, 11, 24))
            maintenance.run()

            now = noonOf(LocalDate(2026, 11, 25))
            maintenance.run()
            assertEquals(listOf(LocalDate(2026, 11, 24), LocalDate(2026, 11, 25)), open().map { it.dueDate })
            val yesterday = open().first()
            assertEquals(TaskState.TODO, yesterday.state)

            now = noonOf(LocalDate(2026, 11, 26))
            maintenance.run()
            assertEquals(listOf(LocalDate(2026, 11, 25), LocalDate(2026, 11, 26)), open().map { it.dueDate })
            assertEquals(
                TaskState.CANCELLED.name,
                database.taskQueries
                    .selectById(yesterday.id)
                    .executeAsOne()
                    .state,
            )
        }
}
