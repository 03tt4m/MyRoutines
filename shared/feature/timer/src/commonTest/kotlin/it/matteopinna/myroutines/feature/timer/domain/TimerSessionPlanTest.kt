package it.matteopinna.myroutines.feature.timer.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

class TimerSessionPlanTest {
    private val start = Instant.fromEpochSeconds(1_800_000_000)
    private val plan = IntervalPlan(workSeconds = 40, restSeconds = 20, rounds = 8)

    private fun session(
        events: List<TimerEvent>,
        plan: IntervalPlan? = this.plan,
        kind: TimerKind = TimerKind.INTERVALS,
        target: Duration? = plan?.total,
    ) = TimerSession(
        id = "s",
        kind = kind,
        title = "",
        taskId = null,
        target = target,
        seriesId = null,
        cycle = null,
        isPaused = TimerMath.isPaused(events),
        startedAt = start,
        events = events,
        plan = plan,
    )

    private fun started() = listOf(TimerEvent(TimerEventKind.START, start))

    @Test
    fun `remaining time is what is left of the current phase`() {
        val running = session(started())
        assertEquals(40.seconds, running.remainingAt(start))
        assertEquals(30.seconds, running.remainingAt(start + 10.seconds))
        assertEquals(20.seconds, running.remainingAt(start + 40.seconds))
        assertEquals(Duration.ZERO, running.remainingAt(start + 1.minutes + 460.seconds))
    }

    @Test
    fun `other kinds keep counting to the target and past it`() {
        val countdown = session(started(), plan = null, kind = TimerKind.COUNTDOWN, target = 10.minutes)
        assertEquals(9.minutes, countdown.remainingAt(start + 1.minutes))
        assertEquals((-1).minutes, countdown.remainingAt(start + 11.minutes))
    }

    @Test
    fun `a pause stops the plan and the phase waits`() {
        val events =
            started() +
                TimerEvent(TimerEventKind.PAUSE, start + 10.seconds) +
                TimerEvent(TimerEventKind.RESUME, start + 100.seconds)
        val resumed = session(events)
        assertEquals(30.seconds, resumed.remainingAt(start + 100.seconds))
        val paused = session(events.take(2))
        assertEquals(30.seconds, paused.remainingAt(start + 500.seconds))
        assertEquals(emptyList(), paused.alertPoints(start + 500.seconds))
    }

    @Test
    fun `there is one alert for every phase and the last one is the end`() {
        val points = session(started()).alertPoints(start)
        assertEquals(15, points.size)
        assertEquals(start + 40.seconds, points.first().at)
        assertEquals(PlanPhase.REST, points.first().entering?.phase)
        assertEquals(start + 60.seconds, points[1].at)
        assertEquals(PlanPhase.WORK, points[1].entering?.phase)
        assertEquals(2, points[1].entering?.round)
        assertEquals(start + plan.total, points.last().at)
        assertNull(points.last().entering)
    }

    @Test
    fun `alerts already passed are left out`() {
        val points = session(started()).alertPoints(start + 45.seconds)
        assertEquals(14, points.size)
        assertEquals(start + 60.seconds, points.first().at)
        assertEquals(emptyList(), session(started()).alertPoints(start + plan.total))
    }

    @Test
    fun `alerts move with the pause`() {
        val events =
            started() +
                TimerEvent(TimerEventKind.PAUSE, start + 10.seconds) +
                TimerEvent(TimerEventKind.RESUME, start + 100.seconds)
        val points = session(events).alertPoints(start + 125.seconds)
        // 40 s of plan time are done at resume + 30 s.
        assertEquals(start + 130.seconds, points.first().at)
    }

    @Test
    fun `a countdown has a single alert at its target`() {
        val countdown = session(started(), plan = null, kind = TimerKind.COUNTDOWN, target = 10.minutes)
        assertEquals(listOf(AlertPoint(start + 10.minutes, null)), countdown.alertPoints(start))
        assertTrue(countdown.alertPoints(start + 11.minutes).isEmpty())
        val stopwatch = session(started(), plan = null, kind = TimerKind.STOPWATCH, target = null)
        assertTrue(stopwatch.alertPoints(start).isEmpty())
    }
}
