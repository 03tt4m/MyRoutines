package it.matteopinna.myroutines.feature.calendar.data

import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.database.task.TaskSync
import it.matteopinna.myroutines.feature.calendar.domain.CalendarEvent
import it.matteopinna.myroutines.feature.calendar.domain.EventKind
import it.matteopinna.myroutines.feature.calendar.domain.EventOrigin
import it.matteopinna.myroutines.feature.calendar.domain.planner.PlanTier
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.toInstant
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

class SqlPlannerSourceBlocksTest : SqlCalendarRepositoriesFixture() {
    @Test
    fun doneGoalBlockCountsOnceForItsGoal() =
        runTest {
            val monday = LocalDate(2026, 11, 2)
            val id =
                save(
                    CalendarEvent(
                        id = "",
                        title = "Inglese",
                        startDate = monday,
                        endDate = monday,
                        startTime = LocalTime(18, 0),
                        endTime = LocalTime(18, 45),
                        kind = EventKind.BLOCK,
                        timeZone = rome,
                        goalId = "goal",
                    ),
                )
            assertEquals("goal", events.observe(id).first()?.goalId)

            assertIs<Outcome.Success<Unit>>(events.logGoalBlock(id, monday))
            assertIs<Outcome.Success<Unit>>(events.logGoalBlock(id, monday))

            val start = LocalDateTime(monday, LocalTime(18, 0)).toInstant(rome).toEpochMilliseconds()
            assertEquals(1L, database.activityEntryQueries.countForGoalAt("goal", start).executeAsOne())
            val linked = database.goalQueries.selectLinkedActivity(start).executeAsList()
            assertEquals(listOf("goal" to 45 * MINUTE_MS), linked.map { it.goal_id to it.duration_ms })
        }

    @Test
    fun replanningKeepsEarlierPlannerBlocksAndUserEvents() =
        runTest {
            fun block(task: String, from: Int, to: Int) =
                CalendarEvent(
                    id = "",
                    title = task,
                    startDate = monday,
                    startTime = LocalTime(from, 0),
                    endTime = LocalTime(to, 0),
                    kind = EventKind.BLOCK,
                    timeZone = rome,
                    taskId = task,
                )
            save(block("mine", 15, 16))
            events.replacePlannerBlocks(monday, 0, listOf(block("early", 9, 10), block("late", 14, 15)))
            events.replacePlannerBlocks(monday, 12 * 60, listOf(block("new", 13, 14)))

            val day = events.observeBetween(monday, monday).first()
            assertEquals(setOf("mine", "early", "new"), day.mapTo(mutableSetOf()) { it.title })
            assertEquals(EventOrigin.USER, day.single { it.title == "mine" }.origin)
            assertEquals(EventOrigin.PLANNER, day.single { it.title == "new" }.origin)
        }

    @Test
    fun plannerCandidatesSkipParentsAndTasksThatAreNotActionable() =
        runTest {
            val now = clock.now().toEpochMilliseconds()

            fun insert(id: String, state: String, parent: String? = null, tier: String = "TARGET") =
                database.taskQueries.insert(
                    id,
                    parent,
                    id,
                    "",
                    state,
                    0,
                    0,
                    null,
                    0,
                    null,
                    45,
                    0,
                    null,
                    now,
                    now,
                    null,
                    null,
                    tier,
                    null,
                    null,
                )
            insert("parent", "TODO")
            insert("child", "TODO", parent = "parent", tier = "ESSENTIAL")
            insert("waiting", "WAITING")
            insert("done", "COMPLETED")
            insert("alone", "IN_PROGRESS")
            val source =
                SqlPlannerSource(
                    database,
                    FakeSettings(),
                    dispatchers,
                    TaskSync(database, outbox, clock),
                    object : it.matteopinna.myroutines.core.task.DependencyBlocker {
                        override fun observeBlocked() = kotlinx.coroutines.flow.flowOf(emptySet<String>())
                    },
                )

            val candidates = source.observeCandidates().first().associateBy { it.id }
            assertEquals(setOf("child", "alone"), candidates.keys)
            assertEquals(PlanTier.ESSENTIAL, candidates.getValue("child").tier)
            assertTrue(candidates.getValue("alone").inProgress)
            assertEquals(45, candidates.getValue("alone").estimateMinutes)
        }

    @Test
    fun replanningMovesFlexibleDeadlinesAndKeepsHardOnes() =
        runTest {
            val now = clock.now().toEpochMilliseconds()

            fun insert(id: String, hard: Long) =
                database.taskQueries.insert(
                    id,
                    null,
                    id,
                    "",
                    "TODO",
                    0,
                    0,
                    "2026-10-30",
                    hard,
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
            insert("flexible", 0)
            insert("hard", 1)
            val source =
                SqlPlannerSource(
                    database,
                    FakeSettings(),
                    dispatchers,
                    TaskSync(database, outbox, clock),
                    object : it.matteopinna.myroutines.core.task.DependencyBlocker {
                        override fun observeBlocked() = kotlinx.coroutines.flow.flowOf(emptySet<String>())
                    },
                )

            source.reschedule(mapOf("flexible" to monday, "hard" to monday))

            val flexible = database.taskQueries.selectById("flexible").executeAsOne()
            assertEquals(monday.toString(), flexible.due_date)
            assertEquals(monday.toString(), flexible.planned_date)
            assertEquals("2026-10-30", flexible.original_due_date)
            val hard = database.taskQueries.selectById("hard").executeAsOne()
            assertEquals("2026-10-30", hard.due_date)
            assertEquals(monday.toString(), hard.planned_date)
        }
}
