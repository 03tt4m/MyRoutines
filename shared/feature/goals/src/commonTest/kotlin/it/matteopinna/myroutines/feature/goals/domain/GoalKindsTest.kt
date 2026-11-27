package it.matteopinna.myroutines.feature.goals.domain

import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/** Consistency, outcome and compound goals (spec §9). */
class GoalKindsTest {
    /** Wednesday. */
    private val today = LocalDate(2026, 11, 25)
    private val start = LocalDate(2026, 11, 1)

    private fun day(dayOfMonth: Int) = LocalDate(2026, 11, dayOfMonth)

    @Test
    fun streakCountsDaysInARowAndSurvivesUntilTheDayIsOver() {
        val goal = Goal("g", "Leggere", GoalKind.CONSISTENCY, Levels(null, 30.0, null), start)
        val activity = listOf(20, 22, 23, 24).map { LoggedTime(day(it), 15.0) }
        // Nothing yet today: the streak 22-24 is still alive.
        val status = GoalEvaluator.evaluate(GoalData(goal, GoalFacts(activity), linkCount = 1), today)
        assertEquals(3.0, status.value)
        assertEquals(RiskLevel.ON_TRACK, status.risk.level)

        val broken = GoalEvaluator.evaluate(GoalData(goal, GoalFacts(activity.dropLast(1)), linkCount = 1), today)
        assertEquals(0.0, broken.value)
        assertIs<RiskReason.StreakBroken>(broken.risk.reasons.single())
    }

    @Test
    fun outcomeGoingDownCountsTheDistanceCovered() {
        val goal =
            Goal(
                "g",
                "Peso",
                GoalKind.OUTCOME,
                Levels(null, 75.0, null),
                start,
                dueDate = day(30),
                unit = "kg",
                startValue = 80.0,
            )
        val entries = listOf(ManualEntry("a", "g", day(5), 79.0), ManualEntry("b", "g", day(20), 77.0))
        val status = GoalEvaluator.evaluate(GoalData(goal, entries = entries), today)
        assertEquals(3.0, status.value)
        assertEquals(5.0, status.levels.target)
        assertEquals(77.0, status.measured)
        assertEquals(0.6f, status.fraction)
        assertNotNull(status.forecast)
        assertTrue(status.risk.proposals.none { it is Proposal.LowerTarget })
    }

    @Test
    fun outcomeNeedsAStartDifferentFromTheTarget() {
        val goal = Goal("g", "Media", GoalKind.OUTCOME, Levels(null, 27.0, null), start, startValue = 27.0)
        assertEquals("startValue", goal.validate()?.field)
    }

    @Test
    fun compoundCountsReachedSubgoals() {
        fun child(id: String, value: Double) =
            GoalData(
                Goal(id, id, GoalKind.QUANTITY, Levels(null, 10.0, null), start, parentId = "c"),
                entries = listOf(ManualEntry("e$id", id, day(3), value)),
            )
        val parent = Goal("c", "Esame", GoalKind.COMPOUND, Levels(null, 2.0, null), start)
        val status =
            GoalEvaluator.evaluate(
                GoalData(parent, subgoals = listOf(child("a", 10.0), child("b", 4.0))),
                today,
            )
        assertEquals(1.0, status.value)
        assertEquals(2, status.subgoals.size)
        // b has been idle for three weeks, so the whole set is at risk and says why.
        assertEquals(RiskLevel.AT_RISK, status.risk.level)
        assertEquals(RiskReason.SubgoalsBehind(1), status.risk.reasons.single())

        val empty = GoalEvaluator.evaluate(GoalData(parent), today)
        assertEquals(RiskLevel.NO_DATA, empty.risk.level)
    }

    @Test
    fun kindsWithoutPeriodRejectOne() {
        val goal = Goal("g", "Serie", GoalKind.CONSISTENCY, Levels(null, 7.0, null), start, GoalPeriod.WEEK)
        assertEquals("period", goal.validate()?.field)
    }
}
