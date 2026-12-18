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

class SqlPlannerBlockedTasksTest : SqlCalendarRepositoriesFixture() {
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
