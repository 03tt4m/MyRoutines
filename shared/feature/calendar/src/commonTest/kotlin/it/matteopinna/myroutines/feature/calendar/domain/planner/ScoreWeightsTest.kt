package it.matteopinna.myroutines.feature.calendar.domain.planner

import it.matteopinna.myroutines.core.goals.GoalPush
import it.matteopinna.myroutines.core.work.WorkContext
import kotlinx.datetime.LocalDate
import kotlin.math.roundToInt
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ScoreWeightsTest {
    private val day = LocalDate(2026, 11, 26)

    private fun task(
        id: String,
        minutes: Int? = 60,
        tier: PlanTier = PlanTier.TARGET,
        due: LocalDate? = null,
        hard: Boolean = false,
        priority: Int = 0,
        context: WorkContext? = null,
    ) = Candidate(
        id,
        id,
        priority,
        asap = false,
        due,
        hard,
        plannedDate = null,
        minutes,
        tier,
        inProgress = false,
        context = context,
    )

    @Test
    fun defaultWeightsAreAllHundred() {
        val weights = ScoreWeights()
        assertEquals(100, weights.deadlines)
        assertEquals(100, weights.priority)
        assertEquals(100, weights.goals)
        assertEquals(100, weights.fit)
    }

    @Test
    fun defaultWeightsLeaveTheScoreIdenticalToToday() {
        val candidate = task("a", due = day, hard = true, priority = 3, tier = PlanTier.ESSENTIAL)
        assertEquals(
            PlannerScoring.score(candidate, day).score,
            PlannerScoring.score(candidate, day, weights = ScoreWeights()).score,
        )
    }

    @Test
    fun encodeDecodeRoundTrip() {
        val weights = ScoreWeights(deadlines = 150, priority = 80, goals = 200, fit = 60)
        assertEquals(weights, ScoreWeights.decode(weights.encode()))
    }

    @Test
    fun decodeOfBrokenValuesReturnsNull() {
        assertNull(ScoreWeights.decode(null))
        assertNull(ScoreWeights.decode(""))
        assertNull(ScoreWeights.decode("100,100"))
        assertNull(ScoreWeights.decode("100,100,100"))
        assertNull(ScoreWeights.decode("100,abc,100,100"))
        assertNull(ScoreWeights.decode("garbage"))
    }

    @Test
    fun deadlinesGroupIsMultiplied() {
        val candidate = task("a", due = LocalDate(2026, 11, 23))
        val base = PlannerScoring.score(candidate, day).score
        val weighted = PlannerScoring.score(candidate, day, weights = ScoreWeights(deadlines = 150)).score
        assertEquals((base * 150 / 100.0).roundToInt(), weighted)
    }

    @Test
    fun priorityGroupIsMultiplied() {
        val candidate = task("a", priority = 3)
        val base = PlannerScoring.score(candidate, day).score
        val weighted = PlannerScoring.score(candidate, day, weights = ScoreWeights(priority = 150)).score
        assertEquals((base * 150 / 100.0).roundToInt(), weighted)
    }

    @Test
    fun goalsGroupIsMultiplied() {
        val goal = GoalPush("g", "Test", offTrack = true)
        val candidate = task("a").copy(goal = goal)
        val base = PlannerScoring.score(candidate, day).score
        val weighted = PlannerScoring.score(candidate, day, weights = ScoreWeights(goals = 200)).score
        assertEquals((base * 200 / 100.0).roundToInt(), weighted)
    }

    @Test
    fun fitGroupIsMultiplied() {
        val candidate = task("a", context = WorkContext.HOME)
        val situation = DaySituation(contexts = setOf(WorkContext.HOME))
        val base = PlannerScoring.score(candidate, day, situation).score
        val weighted = PlannerScoring.score(candidate, day, situation, weights = ScoreWeights(fit = 150)).score
        assertEquals((base * 150 / 100.0).roundToInt(), weighted)
    }

    @Test
    fun pointsAreRoundedToTheNearestInteger() {
        // PRIORITY base 30, at 150% -> 45 exactly.
        val candidate = task("a", priority = 3)
        val weighted = PlannerScoring.score(candidate, day, weights = ScoreWeights(priority = 150)).score
        assertEquals(45, weighted)
    }

    @Test
    fun plannerStyleWeightsMatchTheTable() {
        assertEquals(ScoreWeights(), PlannerStyle.BALANCED.weights)
        assertEquals(
            ScoreWeights(deadlines = 150, priority = 100, goals = 60, fit = 100),
            PlannerStyle.DEADLINE_FIRST.weights,
        )
        assertEquals(
            ScoreWeights(deadlines = 80, priority = 100, goals = 200, fit = 100),
            PlannerStyle.GOALS_FIRST.weights,
        )
    }

    @Test
    fun plannerStyleFromWeightsDetectsThePreset() {
        assertEquals(PlannerStyle.BALANCED, PlannerStyle.fromWeights(ScoreWeights()))
        assertEquals(
            PlannerStyle.DEADLINE_FIRST,
            PlannerStyle.fromWeights(ScoreWeights(deadlines = 150, priority = 100, goals = 60, fit = 100)),
        )
        assertEquals(
            PlannerStyle.GOALS_FIRST,
            PlannerStyle.fromWeights(ScoreWeights(deadlines = 80, priority = 100, goals = 200, fit = 100)),
        )
        assertEquals(
            PlannerStyle.CUSTOM,
            PlannerStyle.fromWeights(ScoreWeights(deadlines = 120, priority = 100, goals = 100, fit = 100)),
        )
    }

    @Test
    fun goalsFirstStyleMakesAtRiskGoalBeatNearDeadline() {
        // With GOALS_FIRST an at-risk goal outranks a task due in three days.
        val goal = GoalPush("g", "Test", offTrack = false)
        val goalTask =
            PlannerScoring.score(
                task("goal").copy(goal = goal),
                day,
                weights = PlannerStyle.GOALS_FIRST.weights,
            )
        val deadlineTask =
            PlannerScoring.score(
                task("deadline", due = LocalDate(2026, 11, 29)),
                day,
                weights = PlannerStyle.GOALS_FIRST.weights,
            )
        assertTrue(goalTask.score > deadlineTask.score)
    }
}
