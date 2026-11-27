package it.matteopinna.myroutines.feature.timer.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

class TimerMathTest {
    private val t0 = Instant.fromEpochMilliseconds(1_000_000_000_000)

    private fun at(minutes: Int) = t0 + minutes.minutes

    private fun event(kind: TimerEventKind, minutes: Int) = TimerEvent(kind, at(minutes))

    @Test
    fun pausesAreNotCounted() {
        val events =
            listOf(
                event(TimerEventKind.START, 0),
                event(TimerEventKind.PAUSE, 10),
                event(TimerEventKind.RESUME, 15),
            )
        assertEquals(20.minutes, TimerMath.runningTime(events, at(25)))
        assertEquals(10.minutes, TimerMath.runningTime(events, at(12)))
    }

    @Test
    fun endedTimerStopsCounting() {
        val events = listOf(event(TimerEventKind.START, 0), event(TimerEventKind.END, 30))
        assertEquals(30.minutes, TimerMath.runningTime(events, at(90)))
    }

    @Test
    fun targetIsReachedAfterThePause() {
        val events =
            listOf(
                event(TimerEventKind.START, 0),
                event(TimerEventKind.PAUSE, 10),
                event(TimerEventKind.RESUME, 15),
            )
        assertEquals(at(30), TimerMath.instantReaching(events, 25.minutes))
    }

    @Test
    fun targetReachedBeforeThePauseKeepsItsInstant() {
        val events = listOf(event(TimerEventKind.START, 0), event(TimerEventKind.PAUSE, 30))
        assertEquals(at(25), TimerMath.instantReaching(events, 25.minutes))
    }

    @Test
    fun pausedBeforeTargetHasNoEnd() {
        val events = listOf(event(TimerEventKind.START, 0), event(TimerEventKind.PAUSE, 10))
        assertNull(TimerMath.instantReaching(events, 25.minutes))
    }

    @Test
    fun workAlertsAtTargetButOnlyCountdownsEndThere() {
        val events = listOf(event(TimerEventKind.START, 0))

        fun session(kind: TimerKind, paused: Boolean = false) =
            TimerSession("s", kind, "", null, 25.minutes, null, null, paused, at(0), events)

        assertEquals(at(25), session(TimerKind.POMODORO_WORK).targetAt())
        assertNull(session(TimerKind.POMODORO_WORK).targetReachedAt())
        assertEquals(at(25), session(TimerKind.COUNTDOWN).targetReachedAt())
        assertNull(session(TimerKind.COUNTDOWN, paused = true).targetAt())
    }

    @Test
    fun commandsAfterTheFirstEndChangeNothing() {
        // Another device resumed and paused after this one ended: the session stays ended at minute 10.
        val events =
            listOf(
                event(TimerEventKind.START, 0),
                event(TimerEventKind.END, 10),
                event(TimerEventKind.RESUME, 12),
                event(TimerEventKind.END, 20),
            )
        assertEquals(10.minutes, TimerMath.runningTime(events, at(30)))
        assertEquals(at(10), TimerMath.endAt(events))
        assertFalse(TimerMath.isPaused(events))
    }

    @Test
    fun duplicatePausesFromTwoDevicesCountOnce() {
        val events =
            listOf(
                event(TimerEventKind.START, 0),
                event(TimerEventKind.PAUSE, 10),
                event(TimerEventKind.PAUSE, 11),
                event(TimerEventKind.RESUME, 15),
            )
        assertEquals(15.minutes, TimerMath.runningTime(events, at(20)))
        assertFalse(TimerMath.isPaused(events))
        assertTrue(TimerMath.isPaused(events.dropLast(1)))
    }
}
