package it.matteopinna.myroutines.feature.calendar.data

import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.database.task.TaskSync
import it.matteopinna.myroutines.feature.calendar.domain.ItemType
import it.matteopinna.myroutines.feature.calendar.domain.review.PlanReview
import it.matteopinna.myroutines.feature.calendar.domain.review.ReviewKind
import it.matteopinna.myroutines.feature.calendar.domain.review.ReviewState
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SqlReviewAndRoutineFeedTest : SqlCalendarRepositoriesFixture() {
    @Test
    fun reviewIsSavedOncePerDayAndTasksMoveWithSync() =
        runTest {
            val now = clock.now().toEpochMilliseconds()
            database.taskQueries.insert(
                "t1",
                null,
                "Esercizi",
                "",
                "TODO",
                0,
                0,
                null,
                0,
                "2026-11-02",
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
            val reviews =
                SqlReviewRepository(database, outbox, TaskSync(database, outbox, clock), ids, clock, dispatchers)

            reviews.save(PlanReview(ReviewKind.DAY, monday, ReviewState.SKIPPED))
            reviews.save(PlanReview(ReviewKind.DAY, monday, ReviewState.DONE, rating = 4, note = " Bene "))
            assertEquals(
                PlanReview(ReviewKind.DAY, monday, ReviewState.DONE, 4, "Bene"),
                reviews.observe(ReviewKind.DAY, monday).first(),
            )
            assertNull(reviews.observe(ReviewKind.WEEK, monday).first())
            assertIs<Outcome.Failure>(reviews.save(PlanReview(ReviewKind.DAY, monday, ReviewState.DONE, rating = 9)))

            reviews.setPlannedDates(mapOf("t1" to LocalDate(2026, 11, 3)))
            val task = database.taskQueries.selectById("t1").executeAsOne()
            assertEquals("2026-11-03", task.planned_date)
            assertEquals(2L, task.version)
            assertEquals(3L, database.syncOutboxQueries.countPending().executeAsOne())

            // "Salta" closes it as skipped with its history, and the answer puts it back.
            val before = (reviews.skipTasks(listOf("t1")) as Outcome.Success).value
            assertEquals(
                "CANCELLED",
                database.taskQueries
                    .selectById("t1")
                    .executeAsOne()
                    .state,
            )
            assertEquals(
                listOf("SKIPPED"),
                database.taskStateChangeQueries
                    .selectForTask("t1")
                    .executeAsList()
                    .map { it.reason },
            )
            reviews.restoreStates(before)
            assertEquals(
                before["t1"],
                database.taskQueries
                    .selectById("t1")
                    .executeAsOne()
                    .state,
            )
        }

    @Test
    fun routineWithAfterTimeTriggerAppearsOnlyWhenTheTimeHasPassed() =
        runTest {
            val monday = LocalDate(2026, 11, 2)
            val now = clock.now().toEpochMilliseconds()
            // Unscheduled routines: one due after 00:00 (true at midnight), one after 23:00 (false).
            database.routineQueries.insert(
                "r-early",
                "Presto",
                "CUSTOM",
                "",
                0,
                null,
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
                "LT00:00",
                null,
                "",
                "",
                "",
                "",
            )
            database.routineQueries.insert(
                "r-late",
                "Tardi",
                "CUSTOM",
                "",
                0,
                null,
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
                "LT23:00",
                null,
                "",
                "",
                "",
                "",
            )
            val titles =
                feed
                    .observe(monday, monday, rome)
                    .first()
                    .filter { it.type == ItemType.ROUTINE }
                    .map { it.title }
            assertTrue("Presto" in titles)
            assertTrue("Tardi" !in titles)
        }

    @Test
    fun plannerExcludesTasksBlockedByNestedTree() =
        runTest {
            val now = clock.now().toEpochMilliseconds()

            fun insert(id: String) =
                database.taskQueries.insert(
                    id,
                    null,
                    id,
                    "",
                    "TODO",
                    0,
                    0,
                    null,
                    0,
                    null,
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
            insert("free")
            insert("blocked")
            val blocker =
                object : it.matteopinna.myroutines.core.task.DependencyBlocker {
                    override fun observeBlocked() = kotlinx.coroutines.flow.flowOf(setOf("blocked"))
                }
            val source =
                SqlPlannerSource(database, FakeSettings(), dispatchers, TaskSync(database, outbox, clock), blocker)
            val ids =
                source
                    .observeCandidates()
                    .first()
                    .map { it.id }
                    .toSet()
            assertTrue("free" in ids)
            assertTrue("blocked" !in ids)
        }
}
