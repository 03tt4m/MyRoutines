package it.matteopinna.myroutines.core.time

import kotlinx.datetime.LocalTime
import kotlin.test.Test
import kotlin.test.assertEquals

class TimeOfMinuteTest {
    @Test
    fun aMinuteInTheDayBecomesItsTime() {
        assertEquals(LocalTime(0, 0), timeOfMinute(0))
        assertEquals(LocalTime(9, 30), timeOfMinute(570))
        assertEquals(LocalTime(23, 59), timeOfMinute(MINUTES_PER_DAY - 1))
    }

    @Test
    fun aValueOutOfRangeDoesNotCrash() {
        assertEquals(LocalTime(0, 0), timeOfMinute(-5))
        assertEquals(LocalTime(23, 59), timeOfMinute(MINUTES_PER_DAY))
        assertEquals(LocalTime(23, 59), timeOfMinute(Int.MAX_VALUE))
    }
}
