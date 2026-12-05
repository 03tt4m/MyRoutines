package it.matteopinna.myroutines.feature.goals.data

import it.matteopinna.myroutines.core.error.AppError
import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.feature.goals.domain.GoalEventKind
import it.matteopinna.myroutines.feature.goals.domain.GoalKind
import it.matteopinna.myroutines.feature.goals.domain.GoalPeriod
import it.matteopinna.myroutines.feature.goals.domain.GoalState
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

class SqlGoalLifecycleTest : SqlGoalRepositoryFixture() {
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
