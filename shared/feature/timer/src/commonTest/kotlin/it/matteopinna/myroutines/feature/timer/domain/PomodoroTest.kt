package it.matteopinna.myroutines.feature.timer.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

class PomodoroTest {
    private val settings = PomodoroSettings()
    private val now = Instant.fromEpochMilliseconds(1_000_000_000_000)

    @Test
    fun everyFourthBreakIsLong() {
        assertEquals(TimerKind.POMODORO_BREAK, settings.breakAfter(1))
        assertEquals(TimerKind.POMODORO_BREAK, settings.breakAfter(3))
        assertEquals(TimerKind.POMODORO_LONG_BREAK, settings.breakAfter(4))
        assertEquals(TimerKind.POMODORO_LONG_BREAK, settings.breakAfter(8))
        assertEquals(15.minutes, settings.breakLength(TimerKind.POMODORO_LONG_BREAK))
    }

    @Test
    fun cycleRestartsAfterTheLongBreak() {
        assertEquals(4, settings.cycleInSet(4))
        assertEquals(1, settings.cycleInSet(5))
    }

    @Test
    fun nextWorkIsOfferedOnlyAfterARecentBreak() {
        val afterBreak = EndedSession(TimerKind.POMODORO_BREAK, "Studio", null, "s1", now - 10.minutes)
        assertNotNull(nextPomodoro(afterBreak, now))
        assertNull(nextPomodoro(afterBreak.copy(endedAt = now - 3.hours), now))
        assertNull(nextPomodoro(afterBreak.copy(kind = TimerKind.POMODORO_WORK), now))
        assertNull(nextPomodoro(null, now))
    }
}
