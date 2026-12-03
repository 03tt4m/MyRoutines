package it.matteopinna.myroutines.feature.goals.data

import app.cash.sqldelight.db.QueryResult
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import it.matteopinna.myroutines.core.coroutines.AppDispatchers
import it.matteopinna.myroutines.core.error.AppError
import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.core.id.IdGenerator
import it.matteopinna.myroutines.database.DeviceIdentityFactory
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import it.matteopinna.myroutines.database.ledger.ActivityLedger
import it.matteopinna.myroutines.database.ledger.LedgerEntry
import it.matteopinna.myroutines.feature.goals.domain.Goal
import it.matteopinna.myroutines.feature.goals.domain.GoalData
import it.matteopinna.myroutines.feature.goals.domain.GoalEventKind
import it.matteopinna.myroutines.feature.goals.domain.GoalKind
import it.matteopinna.myroutines.feature.goals.domain.GoalPeriod
import it.matteopinna.myroutines.feature.goals.domain.GoalState
import it.matteopinna.myroutines.feature.goals.domain.Levels
import it.matteopinna.myroutines.feature.goals.domain.LinkType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import java.util.Properties
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

class SqlGoalRepositoryTest {
    private val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, Properties(), MyRoutinesDatabase.Schema)
    private val database = MyRoutinesDatabase(driver)
    private var counter = 0
    private val ids = IdGenerator { "id-${++counter}" }
    private val rome = TimeZone.of("Europe/Rome")
    private val today = LocalDate(2026, 11, 25)
    private val clock =
        object : Clock {
            override fun now(): Instant = today.atStartOfDayIn(rome).plus(12.hours)
        }
    private val dispatchers = AppDispatchers(Dispatchers.Unconfined, Dispatchers.Unconfined, Dispatchers.Unconfined)
    private val outbox = DeviceIdentityFactory.outbox(database, ids, clock)
    private val ledger = ActivityLedger(database, outbox, ids, clock)
    private val repository = SqlGoalRepository(database, GoalSync(database, outbox), ids, clock, dispatchers)

    private val goal =
        Goal(
            id = "",
            title = "Studiare analisi",
            kind = GoalKind.TIME,
            levels = Levels(300.0, 600.0, 900.0),
            startDate = LocalDate(2026, 11, 1),
            dueDate = LocalDate(2026, 11, 30),
        )

    private suspend fun create(goal: Goal = this.goal): String =
        assertIs<Outcome.Success<String>>(
            repository.create(goal),
        ).value

    private suspend fun data(id: String): GoalData = repository.observeAll(rome).first().single { it.goal.id == id }

    private fun outboxCount(entity: String): Long =
        driver
            .executeQuery(
                null,
                "SELECT count(*) FROM sync_outbox WHERE entity_type = '$entity'",
                { cursor -> QueryResult.Value(if (cursor.next().value) cursor.getLong(0) ?: 0L else 0L) },
                0,
            ).value

    private fun insertTask(
        id: String,
        projectId: String? = null,
        categoryId: String? = null,
        completedAt: Long? = null,
    ) {
        database.taskQueries.insert(
            id,
            null,
            id,
            "",
            if (completedAt == null) "TODO" else "COMPLETED",
            0,
            0,
            null,
            0,
            null,
            null,
            0,
            null,
            1,
            1,
            projectId,
            categoryId,
            "TARGET",
            null,
            null,
        )
        if (completedAt != null) database.taskQueries.updateState("COMPLETED", completedAt, 1, id)
    }

    private fun log(taskId: String?, day: LocalDate, minutes: Int, routineId: String? = null) {
        val start = day.atStartOfDayIn(rome).plus(9.hours)
        ledger.insert(
            LedgerEntry(
                source = "MANUAL",
                title = "Sessione",
                startedAt = start,
                endedAt = start.plus(minutes.minutes),
                duration = minutes.minutes,
                pause = 0.minutes,
                outcome = "COMPLETED",
                taskId = taskId,
                routineId = routineId,
            ),
        )
    }

    @Test
    fun createKeepsTheOriginalLevelsAndQueuesSync() =
        runTest {
            val id = create()
            val stored = data(id).goal
            assertEquals(goal.levels, stored.levels)
            assertEquals(goal.levels, stored.original)
            assertEquals(GoalState.ACTIVE, stored.state)
            assertEquals(1, outboxCount("goal"))
        }

    @Test
    fun linkedActivityCountsOnceThroughTaskProjectCategoryAndRoutine() =
        runTest {
            val id = create()
            database.projectQueries.insert("p1", "Esami", "", "", "ACTIVE", 0, null, null, "c1", 0, 0, 1, 1)
            insertTask("t1", projectId = "p1")
            insertTask("t2", categoryId = "c1")
            insertTask("t3")
            log("t1", LocalDate(2026, 11, 3), 60)
            log("t2", LocalDate(2026, 11, 4), 30)
            log("t3", LocalDate(2026, 11, 5), 45)
            log(null, LocalDate(2026, 11, 6), 20, routineId = "r1")
            log("t1", LocalDate(2026, 10, 20), 500)
            repository.addLink(id, LinkType.PROJECT, "p1")
            repository.addLink(id, LinkType.CATEGORY, "c1")
            repository.addLink(id, LinkType.TASK, "t1")
            repository.addLink(id, LinkType.ROUTINE, "r1")
            repository.addLink(id, LinkType.ROUTINE, "r1")

            val loaded = data(id)
            assertEquals(4, loaded.linkCount)
            // t1 matches three links but counts once; t3 is not linked; October is before the start.
            val minutes =
                loaded.facts.activity
                    .filter { it.day >= goal.startDate }
                    .sumOf { it.minutes }
            assertEquals(110.0, minutes)
            assertEquals(
                setOf("t1", "t2"),
                loaded.facts.tasks
                    .map { it.id }
                    .toSet(),
            )

            val links = repository.observeLinks(id).first()
            assertEquals(
                mapOf(
                    LinkType.PROJECT to "Esami",
                    LinkType.CATEGORY to null,
                    LinkType.TASK to "t1",
                    LinkType.ROUTINE to null,
                ),
                links.associate { it.type to it.title },
            )
            repository.removeLink(links.first { it.type == LinkType.ROUTINE }.id)
            assertEquals(3, data(id).linkCount)
            repository.addLink(id, LinkType.ROUTINE, "r1")
            assertEquals(4, data(id).linkCount)
        }

    @Test
    fun tagLinksCountTasksWithTheTag() =
        runTest {
            val id = create()
            database.labelQueries.insertTag("tag1", "Universita", 0, 1, 1)
            insertTask("t1")
            insertTask("t2")
            database.labelQueries.insertTaskTag("tt1", "t1", "tag1", 1, 1)
            log("t1", LocalDate(2026, 11, 3), 40)
            log("t2", LocalDate(2026, 11, 3), 25)
            repository.addLink(id, LinkType.TAG, "tag1")

            val loaded = data(id)
            assertEquals(listOf("t1"), loaded.facts.tasks.map { it.id })
            assertEquals(40.0, loaded.facts.activity.sumOf { it.minutes })
            assertEquals(
                "Universita",
                repository
                    .observeLinks(id)
                    .first()
                    .single()
                    .title,
            )
        }

    @Test
    fun subgoalsBelongToOneCompoundGoal() =
        runTest {
            val parent = create(goal.copy(kind = GoalKind.COMPOUND, levels = Levels(null, 1.0, null), dueDate = null))
            val child = create(goal.copy(parentId = parent))
            assertEquals(listOf(child), data(parent).subgoals.map { it.goal.id })
            // A plain goal cannot hold subgoals, nor can a subgoal.
            assertIs<Outcome.Failure>(repository.create(goal.copy(parentId = child)))
            val weight =
                create(
                    goal.copy(
                        kind = GoalKind.OUTCOME,
                        levels = Levels(null, 75.0, null),
                        startValue = 80.0,
                        period = GoalPeriod.NONE,
                    ),
                )
            assertEquals(80.0, data(weight).goal.startValue)
        }

    @Test
    fun completedLinkedTasksCarryTheirDay() =
        runTest {
            val id = create(goal.copy(kind = GoalKind.COMPLETION, levels = Levels(null, 100.0, null)))
            val done = LocalDate(2026, 11, 10).atStartOfDayIn(rome).toEpochMilliseconds()
            insertTask("t1", projectId = "p1", completedAt = done)
            insertTask("t2", projectId = "p1")
            repository.addLink(id, LinkType.PROJECT, "p1")
            val tasks = data(id).facts.tasks.sortedBy { it.id }
            assertEquals(LocalDate(2026, 11, 10), tasks[0].completedOn)
            assertNull(tasks[1].completedOn)
        }

    @Test
    fun resizeKeepsTheOriginalAndRecordsHistory() =
        runTest {
            val id = create()
            repository.resize(id, Levels(200.0, 450.0, null), "Esame spostato")
            val stored = data(id).goal
            assertEquals(Levels(200.0, 450.0, null), stored.levels)
            assertEquals(goal.levels, stored.original)
            assertTrue(stored.isResized)
            val event = repository.observeHistory(id).first().single()
            assertEquals(GoalEventKind.RESIZED, event.kind)
            assertEquals(goal.levels, event.oldLevels)
            assertEquals("Esame spostato", event.reason)

            val invalid = repository.resize(id, Levels(500.0, 450.0, null))
            assertIs<AppError.Validation>(assertIs<Outcome.Failure>(invalid).error)
        }

    @Test
    fun completionCannotBeResizedAbove100Percent() =
        runTest {
            val id = create(goal.copy(kind = GoalKind.COMPLETION, levels = Levels(null, 80.0, null)))
            val outcome = repository.resize(id, Levels(null, 120.0, null))
            assertEquals("target", (assertIs<Outcome.Failure>(outcome).error as AppError.Validation).field)
            assertEquals(80.0, data(id).goal.levels.target)
            assertTrue(repository.observeHistory(id).first().isEmpty())
        }

    @Test
    fun lifecycleAndDeadlineChangesGoToHistory() =
        runTest {
            val id = create()
            repository.setState(id, GoalState.PAUSED)
            repository.setState(id, GoalState.ACTIVE)
            repository.setState(id, GoalState.ABANDONED, "Cambiato corso")
            repository.setState(id, GoalState.ABANDONED)
            repository.setState(id, GoalState.ACTIVE)
            repository.updateDetails(data(id).goal.copy(dueDate = LocalDate(2026, 12, 15)), "Più tempo")
            val kinds =
                repository
                    .observeHistory(id)
                    .first()
                    .map { it.kind }
                    .toSet()
            assertEquals(
                setOf(
                    GoalEventKind.PAUSED,
                    GoalEventKind.RESUMED,
                    GoalEventKind.ABANDONED,
                    GoalEventKind.REACTIVATED,
                    GoalEventKind.RESCHEDULED,
                ),
                kinds,
            )
            assertEquals(5, repository.observeHistory(id).first().size)
            assertEquals(LocalDate(2026, 12, 15), data(id).goal.dueDate)
        }

    @Test
    fun milestonesAndEntriesAreSoftDeletedAndRestored() =
        runTest {
            val id = create(goal.copy(kind = GoalKind.QUANTITY, unit = "pagine", period = GoalPeriod.NONE))
            val milestone = assertIs<Outcome.Success<String>>(repository.addMilestone(id, "Metà", 300.0, null)).value
            val entry = assertIs<Outcome.Success<String>>(repository.addEntry(id, today, 25.0, "Capitolo 3")).value
            repository.setMilestoneReached(milestone, true)
            assertTrue(data(id).milestones.single().reachedAt != null)
            assertEquals(25.0, data(id).entries.single().amount)

            repository.deleteMilestone(milestone)
            repository.deleteEntry(entry)
            assertTrue(data(id).milestones.isEmpty() && data(id).entries.isEmpty())
            repository.restoreMilestone(milestone)
            repository.restoreEntry(entry)
            assertEquals(1, data(id).milestones.size)
            assertEquals(1, data(id).entries.size)

            assertIs<Outcome.Failure>(repository.addEntry(id, today, 0.0, ""))
            assertTrue(outboxCount("goal_entry") >= 3)
            assertTrue(outboxCount("goal_milestone") >= 4)
        }

    @Test
    fun deletedGoalsDisappearAndComeBack() =
        runTest {
            val id = create()
            repository.delete(id)
            assertTrue(repository.observeAll(rome).first().isEmpty())
            repository.restore(id)
            assertEquals(1, repository.observeAll(rome).first().size)
            assertIs<AppError.NotFound>(
                assertIs<Outcome.Failure>(repository.setState("missing", GoalState.PAUSED)).error,
            )
        }

    @Test
    fun linkOptionsListOpenItems() =
        runTest {
            database.projectQueries.insert("p1", "Aperto", "", "", "ACTIVE", 0, null, null, null, 0, 0, 1, 1)
            database.projectQueries.insert("p2", "Chiuso", "", "", "COMPLETED", 0, null, null, null, 0, 1, 1, 1)
            insertTask("t1")
            insertTask("t2", completedAt = 5)
            val options = repository.observeLinkOptions().first()
            assertEquals(setOf("p1", "t1"), options.map { it.id }.toSet())
        }
}
