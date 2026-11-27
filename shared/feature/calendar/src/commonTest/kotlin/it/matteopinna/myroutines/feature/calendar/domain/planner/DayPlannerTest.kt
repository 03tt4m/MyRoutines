package it.matteopinna.myroutines.feature.calendar.domain.planner

import it.matteopinna.myroutines.core.goals.GoalPush
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class DayPlannerTest {
    private val day = LocalDate(2026, 11, 26)
    private val window = Availability(LocalTime(9, 0), LocalTime(13, 0), capacityPercent = 100, bufferMinutes = 10)

    private fun task(
        id: String,
        minutes: Int? = 60,
        tier: PlanTier = PlanTier.TARGET,
        due: LocalDate? = null,
        hard: Boolean = false,
        priority: Int = 0,
    ) = Candidate(id, id, priority, asap = false, due, hard, plannedDate = null, minutes, tier, inProgress = false)

    private fun scored(vararg tasks: Candidate) = tasks.map { PlannerScoring.score(it, day) }

    @Test
    fun scoreExplainsEveryPoint() {
        val scored =
            PlannerScoring.score(
                task("a", due = day, hard = true, priority = 3, tier = PlanTier.ESSENTIAL),
                day,
            )
        assertEquals(
            listOf(Reason.DUE_TODAY to 50, Reason.HARD_DEADLINE to 20, Reason.PRIORITY to 30, Reason.ESSENTIAL to 40),
            scored.factors.map { it.reason to it.points },
        )
        assertEquals(140, scored.score)
    }

    @Test
    fun goalThatNeedsAPushRaisesTheScoreWithItsTitle() {
        val plain = PlannerScoring.score(task("a"), day)
        val atRisk = PlannerScoring.score(task("a").copy(goal = GoalPush("g", "Leggere", offTrack = false)), day)
        val offTrack = PlannerScoring.score(task("a").copy(goal = GoalPush("g", "Leggere", offTrack = true)), day)
        assertEquals(Reason.GOAL_AT_RISK, atRisk.factors.single().reason)
        assertEquals("Leggere", atRisk.factors.single().detail)
        assertTrue(offTrack.score > atRisk.score && atRisk.score > plain.score)
    }

    @Test
    fun blockForAGoalIsPlannedWithTheDefaultLengthAndItsReason() {
        val goal = Candidate.forGoal(GoalPush("g", "Correre", offTrack = true))
        assertTrue(goal.forGoal)
        assertFalse(task("a").copy(goal = GoalPush("g", "Correre", offTrack = true)).forGoal)
        val plan = DayPlanner.plan(window, 0, emptyList(), scored(goal))
        assertEquals(listOf("goal:g"), plan.blocks.map { it.scored.candidate.id })
        assertTrue(PlannerScoring.score(goal, day).factors.any { it.reason == Reason.GOAL_OFF_TRACK })
    }

    @Test
    fun overdueWeighsMoreTheLaterItIs() {
        val oneDay = PlannerScoring.score(task("a", due = LocalDate(2026, 11, 25)), day).score
        val oneWeek = PlannerScoring.score(task("b", due = LocalDate(2026, 11, 19)), day).score
        assertTrue(oneWeek > oneDay)
    }

    @Test
    fun freeSlotsLeaveOutCommitments() {
        assertEquals(listOf(540..600, 660..780), DayPlanner.freeSlots(540, 780, listOf(600..660)))
        assertEquals(listOf(600..780), DayPlanner.freeSlots(540, 780, listOf(500..600)))
    }

    @Test
    fun tasksGoAroundCommitmentsWithBuffers() {
        // A meeting from 10:00 to 11:00: with 10 minute buffers the free slots are 9:00-9:50 and 11:10-13:00.
        val plan = DayPlanner.plan(window, 0, listOf(600..660), scored(task("long", 90), task("short", 30)))
        assertEquals(
            listOf("short" to 540, "long" to 670),
            plan.blocks.map { it.scored.candidate.id to it.startMinute },
        )
        assertEquals(50 + 110, plan.freeMinutes)
    }

    @Test
    fun capacityKeepsPartOfTheFreeTimeFree() {
        val half = window.copy(capacityPercent = 50)
        val plan = DayPlanner.plan(half, 0, emptyList(), scored(task("a"), task("b"), task("c")))
        assertEquals(120, plan.capacityMinutes)
        assertEquals(2, plan.blocks.size)
        assertEquals(listOf("c"), plan.left.map { it.candidate.id })
    }

    @Test
    fun essentialWorkMayUseTheReserveAndOptionalWorkGoesFirst() {
        val tight = window.copy(capacityPercent = 25)
        val plan =
            DayPlanner.plan(
                tight,
                0,
                emptyList(),
                scored(
                    task("optional", tier = PlanTier.OPTIONAL, priority = 3),
                    task("essential", tier = PlanTier.ESSENTIAL),
                ),
            )
        assertEquals(listOf("essential"), plan.blocks.map { it.scored.candidate.id })
        assertEquals(listOf("optional"), plan.left.map { it.candidate.id })
        assertTrue(plan.essentialLeft.isEmpty())
    }

    @Test
    fun overloadCountsOnlyWhatBelongsToToday() {
        val plan =
            DayPlanner.plan(
                window,
                12 * 60,
                emptyList(),
                scored(task("today", 60, due = day), task("due today too", 60, due = day), task("someday", 120)),
            )
        assertEquals(1, plan.blocks.size)
        assertEquals(60, plan.deficitMinutes)
    }

    @Test
    fun planStartsFromNowAndUsesTheDefaultLength() {
        val plan = DayPlanner.plan(window, 11 * 60 + 5, emptyList(), scored(task("no estimate", minutes = null)))
        val block = plan.blocks.single()
        assertEquals(11 * 60 + 5, block.startMinute)
        assertEquals(30, block.endMinute - block.startMinute)
    }

    @Test
    fun availabilityRoundTripsAndRejectsNonsense() {
        assertEquals(window, Availability.decode(window.encode()))
        assertNull(Availability.decode("600,540,70,10,30"))
        assertNull(Availability.decode("garbage"))
    }
}
