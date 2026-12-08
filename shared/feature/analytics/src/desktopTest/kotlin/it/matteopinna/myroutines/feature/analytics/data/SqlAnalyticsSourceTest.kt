@file:Suppress("ktlint:standard:max-line-length")

package it.matteopinna.myroutines.feature.analytics.data

import it.matteopinna.myroutines.feature.analytics.domain.ActivityOutcome
import it.matteopinna.myroutines.feature.analytics.domain.InterruptionCause
import it.matteopinna.myroutines.feature.analytics.domain.RunState
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SqlAnalyticsSourceTest : SqlAnalyticsSourceFixture() {
    @Test
    fun ledgerEntriesCarryTheirProjectAndInheritedCategory() =
        runTest {
            seed()
            val activities = data().activities
            assertEquals(listOf("a1", "a2"), activities.map { it.id })
            val first = activities[0]
            assertEquals(true, first.focus)
            assertEquals("Tesi", first.project?.name)
            assertEquals("Studio", first.category?.name) // from the project
            assertEquals(2, first.interruptions)
            assertEquals(ActivityOutcome.COMPLETED, first.outcome)
            val second = activities[1]
            assertEquals(false, second.focus)
            assertNull(second.project)
            assertEquals("Studio", second.category?.name) // from the task itself
        }

    @Test
    fun deletedEntriesAreLeftOut() =
        runTest {
            seed()
            sql("UPDATE activity_entry SET deleted_at = 1 WHERE id = 'a1'")
            assertEquals(listOf("a2"), data().activities.map { it.id })
        }

    @Test
    fun periodEdgesFollowTheTimeZone() =
        runTest {
            val rome = TimeZone.of("Europe/Rome")
            // 23:30 on Sunday 29th in Rome is inside the week; at(30, 0) UTC is already Monday 1:00 in Rome.
            entry(
                "in",
                "TIMER",
                null,
                LocalDate(2026, 11, 29).atStartOfDayIn(rome).toEpochMilliseconds() + 23 * 60 * minute,
                30,
            )
            entry("out", "TIMER", null, LocalDate(2026, 11, 30).atStartOfDayIn(rome).toEpochMilliseconds(), 30)
            assertEquals(
                listOf("in"),
                source
                    .observe(week, rome)
                    .first()
                    .activities
                    .map { it.id },
            )
        }

    @Test
    fun tasksIncludeCompletedAndAllTheirTrackedTime() =
        runTest {
            seed()
            val tasks = data().tasks
            val done = tasks.single { it.id == "t1" }
            assertTrue(done.done)
            assertEquals(LocalDate(2026, 11, 24), done.completedOn)
            assertEquals(60 * minute, done.trackedMs)
            assertEquals(60, done.estimateMinutes)
            // An open task with no date in the week does not show up.
            assertTrue(tasks.none { it.id == "t2" })
        }

    @Test
    fun interruptionsComeFromSessionsStartedInThePeriod() =
        runTest {
            database.timerSessionQueries.insert(
                "s1",
                "POMODORO_WORK",
                "",
                null,
                null,
                null,
                null,
                "ENDED",
                at(23, 9),
                "dev",
                0,
                0,
                null,
                0,
                0,
                null,
                "STANDARD",
            )
            database.timerInterruptionQueries.insert("i1", "s1", "PHONE", null, at(23, 9, 10), "dev", 0)
            database.timerInterruptionQueries.closeOpen(at(23, 9, 15), "s1")
            val found = data().interruptions.single()
            assertEquals(InterruptionCause.PHONE, found.category)
            assertEquals(5 * minute, found.durationMs)
        }

    @Test
    fun plannerBlocksAndRoutineRunsAndReviews() =
        runTest {
            sql(
                "INSERT INTO calendar_event(id, title, kind, start_date, start_minute, end_date, end_minute, time_zone, created_at, updated_at, origin) VALUES ('e1', 'Blocco', 'BLOCK', '2026-11-23', 540, '2026-11-23', 660, 'UTC', 0, 0, 'PLANNER')",
            )
            sql(
                "INSERT INTO calendar_event(id, title, kind, start_date, start_minute, end_date, end_minute, time_zone, created_at, updated_at, origin) VALUES ('e2', 'Lezione', 'EVENT', '2026-11-23', 540, '2026-11-23', 660, 'UTC', 0, 0, 'USER')",
            )
            database.routineQueries.insert(
                "r1",
                "Mattina",
                "MORNING",
                "",
                0,
                null,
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
                "",
            )
            database.routineRunQueries.insert(
                "run1",
                "r1",
                "Mattina",
                "STANDARD",
                "PLANNED",
                "2026-11-24",
                "COMPLETED",
                at(24, 7),
                at(24, 8),
                "dev",
                0,
                0,
                null,
            )
            database.planReviewQueries.insert("rev1", "DAY", "2026-11-24", "DONE", 4, "", 0, 0)
            val result = data()
            assertEquals(120, result.blocks.single().minutes) // the user's own event is not planned time
            assertEquals(RunState.COMPLETED, result.runs.single().state)
            assertEquals(4, result.reviews.single().rating)
            assertTrue(result.reviews.single().closed)
        }
}
