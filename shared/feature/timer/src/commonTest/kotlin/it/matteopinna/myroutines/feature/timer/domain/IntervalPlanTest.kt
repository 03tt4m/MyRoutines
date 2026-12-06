package it.matteopinna.myroutines.feature.timer.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

class IntervalPlanTest {
    private val intervals = IntervalPlan(workSeconds = 40, restSeconds = 20, rounds = 8)

    @Test
    fun `intervals alternate work and rest and end with work`() {
        val segments = intervals.segments
        assertEquals(15, segments.size)
        assertEquals(PlanPhase.WORK, segments.first().phase)
        assertEquals(PlanPhase.WORK, segments.last().phase)
        assertEquals(8, segments.count { it.phase == PlanPhase.WORK })
        assertEquals(7, segments.count { it.phase == PlanPhase.REST })
        assertEquals((8 * 40 + 7 * 20).seconds, intervals.total)
        assertFalse(intervals.isProgressive)
    }

    @Test
    fun `position follows the running time through every boundary`() {
        val start = intervals.positionAt(Duration.ZERO)
        assertEquals(PlanPhase.WORK, start.segment.phase)
        assertEquals(40.seconds, start.remaining)

        val justBefore = intervals.positionAt(40.seconds - 1.milliseconds)
        assertEquals(PlanPhase.WORK, justBefore.segment.phase)
        assertEquals(1.milliseconds, justBefore.remaining)

        val rest = intervals.positionAt(40.seconds)
        assertEquals(PlanPhase.REST, rest.segment.phase)
        assertEquals(1, rest.segment.round)
        assertEquals(20.seconds, rest.remaining)

        val second = intervals.positionAt(60.seconds)
        assertEquals(PlanPhase.WORK, second.segment.phase)
        assertEquals(2, second.segment.round)
        assertEquals(8, second.rounds)
    }

    @Test
    fun `at the end and after it the plan is finished with nothing left`() {
        val end = intervals.positionAt(intervals.total)
        assertTrue(end.finished)
        assertEquals(Duration.ZERO, end.remaining)
        assertEquals(8, end.segment.round)

        val later = intervals.positionAt(intervals.total + 5.hours)
        assertTrue(later.finished)
        assertEquals(Duration.ZERO, later.remaining)
        assertFalse(intervals.positionAt(intervals.total - 1.milliseconds).finished)
    }

    @Test
    fun `a negative running time counts as the start`() {
        val position = intervals.positionAt((-5).seconds)
        assertEquals(PlanPhase.WORK, position.segment.phase)
        assertEquals(40.seconds, position.remaining)
    }

    @Test
    fun `no rest means back to back work`() {
        val plan = IntervalPlan(workSeconds = 30, restSeconds = 0, rounds = 3)
        assertEquals(3, plan.segments.size)
        assertTrue(plan.segments.all { it.phase == PlanPhase.WORK })
        assertEquals(90.seconds, plan.total)
        assertEquals(2, plan.positionAt(30.seconds).segment.round)
    }

    @Test
    fun `a single round has no rest after it`() {
        val plan = IntervalPlan(workSeconds = 60, restSeconds = 30, rounds = 1)
        assertEquals(1, plan.segments.size)
        assertEquals(60.seconds, plan.total)
    }

    @Test
    fun `progressive work grows by the step on every round`() {
        val plan = IntervalPlan(workSeconds = 60, restSeconds = 30, rounds = 5, stepSeconds = 30)
        assertTrue(plan.isProgressive)
        val works = plan.segments.filter { it.phase == PlanPhase.WORK }.map { it.duration }
        assertEquals(listOf(60.seconds, 90.seconds, 120.seconds, 150.seconds, 180.seconds), works)
        assertEquals((600 + 4 * 30).seconds, plan.total)
        assertEquals(PlanPhase.REST, plan.positionAt(60.seconds).segment.phase)
        // 60 + 30 rest + 90 = 180: the third round starts after its rest.
        assertEquals(3, plan.positionAt(210.seconds).segment.round)
    }

    @Test
    fun `limits are inclusive and invalid values are named`() {
        assertNull(IntervalPlan(IntervalPlan.MIN_WORK, 0, 1).validate())
        assertEquals("workSeconds", IntervalPlan(IntervalPlan.MIN_WORK - 1, 0, 1).validate()?.field)
        assertEquals("restSeconds", IntervalPlan(40, IntervalPlan.MAX_REST + 1, 2).validate()?.field)
        assertEquals("rounds", IntervalPlan(40, 20, 0).validate()?.field)
        assertEquals("rounds", IntervalPlan(40, 20, IntervalPlan.MAX_ROUNDS + 1).validate()?.field)
        assertEquals("stepSeconds", IntervalPlan(40, 20, 2, IntervalPlan.MAX_STEP + 1).validate()?.field)
        assertNull(IntervalPlan(40, 20, IntervalPlan.MAX_ROUNDS).validate())
    }

    @Test
    fun `a plan longer than twelve hours is rejected`() {
        assertNull(IntervalPlan(IntervalPlan.MAX_WORK, 0, 6).validate())
        assertEquals("total", IntervalPlan(IntervalPlan.MAX_WORK, 0, 7).validate()?.field)
    }

    @Test
    fun `a progressive plan whose last work is too long is rejected`() {
        assertEquals("workSeconds", IntervalPlan(7_000, 0, 3, 1_800).validate()?.field)
    }

    @Test
    fun `text round trips and anything else is not a plan`() {
        val plan = IntervalPlan(60, 30, 5, 30)
        assertEquals("60,30,5,30", plan.encode())
        assertEquals(plan, IntervalPlan.decode(plan.encode()))
        assertNotNull(IntervalPlan.decode(" 40 , 20 , 8 , 0 "))

        assertNull(IntervalPlan.decode(null))
        assertNull(IntervalPlan.decode(""))
        assertNull(IntervalPlan.decode("40,20,8"))
        assertNull(IntervalPlan.decode("40,20,8,0,1"))
        assertNull(IntervalPlan.decode("a,b,c,d"))
        assertNull(IntervalPlan.decode("1,0,8,0"))
        assertNull(IntervalPlan.decode("40,20,999999999999,0"))
    }
}
