package it.matteopinna.myroutines.feature.calendar.data

import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.feature.calendar.domain.EditScope
import it.matteopinna.myroutines.feature.calendar.domain.ItemType
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SqlEventSeriesTest : SqlCalendarRepositoriesFixture() {
    @Test
    fun editingFromAnOccurrenceOnSplitsTheSeries() =
        runTest {
            val id = save(weekly)
            val sixteenth = LocalDate(2026, 11, 16)
            events.saveOccurrence(
                id,
                sixteenth,
                weekly.copy(title = "Nuovo orario", startDate = sixteenth, endDate = sixteenth),
                EditScope.FOLLOWING,
            )

            assertEquals(
                LocalDate(2026, 11, 15),
                events
                    .observe(id)
                    .first()!!
                    .recurrence.until,
            )
            assertEquals(
                listOf(
                    "Lezione" to monday,
                    "Lezione" to LocalDate(2026, 11, 9),
                    "Nuovo orario" to sixteenth,
                    "Nuovo orario" to LocalDate(2026, 11, 23),
                ),
                starts(monday, LocalDate(2026, 11, 23)),
            )
        }

    @Test
    fun editingAllFromALaterOccurrenceMovesTheWholeSeries() =
        runTest {
            val id = save(weekly)
            val ninth = LocalDate(2026, 11, 9)
            val tuesday = LocalDate(2026, 11, 10)
            val edited =
                weekly.copy(
                    startDate = tuesday,
                    endDate = tuesday,
                    recurrence = weekly.recurrence.copy(days = setOf(DayOfWeek.TUESDAY)),
                )
            events.saveOccurrence(id, ninth, edited, EditScope.ALL)

            assertEquals(LocalDate(2026, 11, 3), events.observe(id).first()!!.startDate)
        }

    @Test
    fun deletingOneOccurrenceAndRestoringTheWholeEvent() =
        runTest {
            val id = save(weekly)
            events.delete(id, LocalDate(2026, 11, 9), EditScope.THIS)
            assertEquals(
                listOf(monday, LocalDate(2026, 11, 16)),
                starts(monday, LocalDate(2026, 11, 16)).map { it.second },
            )

            events.delete(id)
            assertNull(events.observe(id).first())
            events.restore(id)
            assertTrue(events.observe(id).first() != null)
        }

    @Test
    fun invalidEventIsNotSaved() =
        runTest {
            val outcome = events.save(weekly.copy(endTime = LocalTime(8, 0)))
            assertIs<Outcome.Failure>(outcome)
            assertEquals(0L, database.syncOutboxQueries.countPending().executeAsOne())
        }

    @Test
    fun feedShowsDeadlinesPlannedTasksAndRoutines() =
        runTest {
            val now = clock.now().toEpochMilliseconds()
            database.taskQueries.insert(
                "t1",
                null,
                "Consegna",
                "",
                "TODO",
                0,
                0,
                "2026-11-04",
                1,
                "2026-11-03",
                null,
                0,
                null,
                now,
                now,
                null,
                null,
                "TARGET",
                null,
                null,
            )
            // Monday and Wednesday at 7:00.
            database.routineQueries.insert(
                "r1",
                "Mattina",
                "MORNING",
                "",
                5L,
                7 * 60L,
                "STANDARD",
                0,
                now,
                now,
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
                "",
            )
            // Step 4b: every three days from Monday, without Thursday.
            database.routineQueries.insert(
                "r2",
                "Piante",
                "HABIT",
                "",
                127L,
                null,
                "STANDARD",
                1,
                now,
                now,
                "DAY",
                3,
                "2026-11-02",
                "2026-11-05",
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
                "",
            )

            val items = feed.observe(monday, LocalDate(2026, 11, 8), rome).first()
            val deadline = items.single { it.type == ItemType.DEADLINE }
            assertEquals(LocalDate(2026, 11, 4), deadline.start.date)
            assertTrue(deadline.hardDeadline)
            assertEquals(LocalDate(2026, 11, 3), items.single { it.type == ItemType.PLANNED_TASK }.start.date)
            val routines = items.filter { it.type == ItemType.ROUTINE && it.title == "Mattina" }
            val plants = items.filter { it.type == ItemType.ROUTINE && it.title == "Piante" }
            assertEquals(listOf(LocalDate(2026, 11, 2), LocalDate(2026, 11, 8)), plants.map { it.start.date })
            assertEquals(listOf(monday, LocalDate(2026, 11, 4)), routines.map { it.start.date })
            assertEquals(LocalTime(7, 30), routines.first().end.time)
        }
}
