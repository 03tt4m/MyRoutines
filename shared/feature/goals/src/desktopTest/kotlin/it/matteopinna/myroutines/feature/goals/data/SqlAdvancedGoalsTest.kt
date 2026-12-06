package it.matteopinna.myroutines.feature.goals.data

import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.feature.goals.domain.Goal
import it.matteopinna.myroutines.feature.goals.domain.GoalKind
import it.matteopinna.myroutines.feature.goals.domain.GoalPeriod
import it.matteopinna.myroutines.feature.goals.domain.Levels
import it.matteopinna.myroutines.feature.goals.domain.LinkType
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

/** Nested compound goals, bonus and maximum levels, keyword links (ADR 0025). */
class SqlAdvancedGoalsTest : SqlGoalRepositoryFixture() {
    private val group get() = goal.copy(kind = GoalKind.COMPOUND, levels = Levels(null, 1.0, null), dueDate = null)

    @Test
    fun compoundGoalsNestAndTheOuterOneSeesTheInnerOnes() =
        runTest {
            val outer = create(group)
            val inner = create(group.copy(parentId = outer))
            val leaf = create(goal.copy(parentId = inner))

            val seen = data(outer).subgoals.single()
            assertEquals(inner, seen.goal.id)
            assertEquals(listOf(leaf), seen.subgoals.map { it.goal.id })
        }

    @Test
    fun aGoalCannotEndUpInsideItselfOrTooDeep() =
        runTest {
            val outer = create(group)
            val inner = create(group.copy(parentId = outer))

            // Moving the outer goal under the inner one would close a loop.
            assertIs<Outcome.Failure>(repository.updateDetails(data(outer).goal.copy(parentId = inner), ""))

            var parent = inner
            repeat(Goal.MAX_DEPTH - 1) { parent = create(group.copy(parentId = parent)) }
            assertIs<Outcome.Failure>(repository.create(group.copy(parentId = parent)))
        }

    @Test
    fun bonusAndMaximumAreStoredAndChecked() =
        runTest {
            val id = create(goal.copy(levels = Levels(300.0, 600.0, 900.0, bonus = 1_200.0, maximum = 1_500.0)))

            assertEquals(Levels(300.0, 600.0, 900.0, 1_200.0, 1_500.0), data(id).goal.levels)
            assertIs<Outcome.Failure>(repository.create(goal.copy(levels = Levels(null, 600.0, 900.0, bonus = 700.0))))
            assertIs<Outcome.Failure>(repository.create(goal.copy(levels = Levels(null, 600.0, null, maximum = 500.0))))

            repository.resize(id, Levels(300.0, 600.0, 900.0, 1_000.0, 2_000.0), "Più ambizioso")
            assertEquals(1_000.0, data(id).goal.levels.bonus)
        }

    @Test
    fun aKeywordLinkCountsTasksWithTheWordInTheTitle() =
        runTest {
            val id =
                create(goal.copy(kind = GoalKind.QUANTITY, levels = Levels(null, 3.0, null), period = GoalPeriod.NONE))
            insertTask("t1", title = "Ripasso di analisi", completedAt = 1_800_000_000_000)
            insertTask("t2", title = "Comprare il pane", completedAt = 1_800_000_000_000)
            assertIs<Outcome.Success<Unit>>(repository.addLink(id, LinkType.KEYWORD, "ANALISI"))

            assertEquals(listOf("t1"), data(id).facts.tasks.map { it.id })
            assertEquals(
                "ANALISI",
                repository
                    .observeLinks(id)
                    .first()
                    .single()
                    .title,
            )
        }
}
