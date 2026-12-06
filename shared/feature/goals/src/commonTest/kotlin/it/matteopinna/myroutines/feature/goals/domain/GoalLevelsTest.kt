package it.matteopinna.myroutines.feature.goals.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

/** Bonus and maximum levels (ADR 0025). */
class GoalLevelsTest {
    private val levels = Levels(minimum = 3.0, target = 6.0, ideal = 9.0, bonus = 12.0, maximum = 15.0)

    @Test
    fun theBonusIsTheHighestLevelReached() {
        assertEquals(Reached.NONE, GoalEvaluator.reachedLevel(levels, 1.0))
        assertEquals(Reached.MINIMUM, GoalEvaluator.reachedLevel(levels, 4.0))
        assertEquals(Reached.TARGET, GoalEvaluator.reachedLevel(levels, 7.0))
        assertEquals(Reached.IDEAL, GoalEvaluator.reachedLevel(levels, 10.0))
        assertEquals(Reached.BONUS, GoalEvaluator.reachedLevel(levels, 12.0))
    }

    @Test
    fun levelsMustGoUpInOrder() {
        assertNull(levels.validate())
        assertNotNull(levels.copy(bonus = 8.0).validate())
        assertNotNull(levels.copy(maximum = 10.0).validate())
        assertNotNull(levels.copy(ideal = null, bonus = 5.0).validate())
        assertNull(Levels(null, 6.0, null, maximum = 6.0).validate())
    }
}
