package it.matteopinna.myroutines.feature.timer.presentation

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

class TimeFormatTest {
    @Test
    fun clock() {
        assertEquals("0:00", clockText(999.milliseconds))
        assertEquals("25:00", clockText(25.minutes))
        assertEquals("1:02:03", clockText(1.hours + 2.minutes + 3.seconds))
    }

    @Test
    fun remainingRoundsUp() {
        assertEquals("0:01", clockText(1.milliseconds, roundUp = true))
        assertEquals("24:59", clockText(25.minutes - 1.seconds, roundUp = true))
    }

    @Test
    fun durations() {
        assertEquals("45 s", durationText(45.seconds))
        assertEquals("25 min", durationText(25.minutes))
        assertEquals("2 h", durationText(2.hours))
        assertEquals("1 h 5 min", durationText(1.hours + 5.minutes))
    }
}
