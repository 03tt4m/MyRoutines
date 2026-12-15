package it.matteopinna.myroutines.feature.calendar.data

import it.matteopinna.myroutines.feature.calendar.domain.ItemType
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals

/** A routine that no longer repeats keeps the days it had before the change, as history. */
class RoutineHistoryFeedTest : SqlCalendarRepositoriesFixture() {
    @Test
    fun routineThatStoppedRepeatingKeepsItsPastDays() =
        runTest {
            // Every Monday until 2026-11-04, then "only when started by hand" (no days).
            insertRoutine(days = 0, history = "2026-11-04|1|WEEK|1|")
            val days = routineDays(LocalDate(2026, 10, 19), LocalDate(2026, 11, 16))
            assertEquals(listOf("2026-10-19", "2026-10-26", "2026-11-02"), days)
        }

    @Test
    fun routineWithoutDaysAndWithoutHistoryStaysOutOfTheCalendar() =
        runTest {
            insertRoutine(days = 0, history = "")
            assertEquals(emptyList(), routineDays(LocalDate(2026, 10, 19), LocalDate(2026, 11, 16)))
        }

    private suspend fun routineDays(from: LocalDate, to: LocalDate): List<String> =
        feed
            .observe(from, to, rome)
            .first()
            .filter { it.type == ItemType.ROUTINE }
            .map { it.start.date.toString() }
            .sorted()

    private fun insertRoutine(days: Long, history: String) {
        database.routineQueries.insert(
            "r-history",
            "Allenamento",
            "CUSTOM",
            "",
            days,
            480,
            "STANDARD",
            0,
            0,
            0,
            "WEEK",
            1,
            null,
            "",
            "STEPS",
            null,
            null,
            0,
            "ALL",
            "",
            null,
            "",
            "",
            "",
            history,
        )
    }
}
