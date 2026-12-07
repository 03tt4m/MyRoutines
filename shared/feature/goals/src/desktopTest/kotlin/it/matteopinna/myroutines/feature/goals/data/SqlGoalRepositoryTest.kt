package it.matteopinna.myroutines.feature.goals.data

import it.matteopinna.myroutines.core.error.AppError
import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.feature.goals.domain.GoalEventKind
import it.matteopinna.myroutines.feature.goals.domain.GoalKind
import it.matteopinna.myroutines.feature.goals.domain.GoalPeriod
import it.matteopinna.myroutines.feature.goals.domain.GoalState
import it.matteopinna.myroutines.feature.goals.domain.Levels
import it.matteopinna.myroutines.feature.goals.domain.LinkType
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.datetime.atStartOfDayIn
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.minutes

class SqlGoalRepositoryTest : SqlGoalRepositoryFixture() {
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
    fun templateLinksCountTasksMadeFromTheTemplate() =
        runTest {
            val id = create()
            insertTask("t1")
            insertTask("t2")
            database.taskQueries.setTemplate(templateId = "tpl", id = "t1")
            log("t1", LocalDate(2026, 11, 3), 40)
            log("t2", LocalDate(2026, 11, 3), 25)
            repository.addLink(id, LinkType.TEMPLATE, "tpl")

            val loaded = data(id)
            assertEquals(listOf("t1"), loaded.facts.tasks.map { it.id })
            assertEquals(40.0, loaded.facts.activity.sumOf { it.minutes })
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
}
