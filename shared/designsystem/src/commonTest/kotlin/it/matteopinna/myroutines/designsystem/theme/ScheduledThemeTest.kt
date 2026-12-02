package it.matteopinna.myroutines.designsystem.theme

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ScheduledThemeTest {
    @Test
    fun defaultWindowIsLightBetweenSevenAndTwenty() {
        // Light 07:00 (420) .. 20:00 (1200), dark outside.
        assertFalse(isDarkAt(7 * 60, 7 * 60, 20 * 60))
        assertFalse(isDarkAt(12 * 60, 7 * 60, 20 * 60))
        assertFalse(isDarkAt(20 * 60 - 1, 7 * 60, 20 * 60))
        assertTrue(isDarkAt(7 * 60 - 1, 7 * 60, 20 * 60))
        assertTrue(isDarkAt(20 * 60, 7 * 60, 20 * 60))
        assertTrue(isDarkAt(23 * 60, 7 * 60, 20 * 60))
    }

    @Test
    fun windowWrappingPastMidnightSpansBothEdges() {
        // Light 22:00 (1320) .. 06:00 (360), wrapping midnight.
        assertFalse(isDarkAt(23 * 60, 22 * 60, 6 * 60))
        assertFalse(isDarkAt(2 * 60, 22 * 60, 6 * 60))
        assertFalse(isDarkAt(22 * 60, 22 * 60, 6 * 60))
        assertTrue(isDarkAt(6 * 60, 22 * 60, 6 * 60))
        assertTrue(isDarkAt(12 * 60, 22 * 60, 6 * 60))
        assertTrue(isDarkAt(22 * 60 - 1, 22 * 60, 6 * 60))
    }

    @Test
    fun equalBoundsMeanDarkAllDay() {
        assertTrue(isDarkAt(0, 9 * 60, 9 * 60))
        assertTrue(isDarkAt(12 * 60, 9 * 60, 9 * 60))
    }

    @Test
    fun minutesUntilBoundaryFindsNextEdge() {
        assertEquals(8 * 60, minutesUntilBoundary(12 * 60, 7 * 60, 20 * 60))
        assertEquals(60, minutesUntilBoundary(19 * 60, 7 * 60, 20 * 60))
        // At 20:00 the next edge is 07:00 tomorrow.
        assertEquals(11 * 60, minutesUntilBoundary(20 * 60, 7 * 60, 20 * 60))
        // Wrapping window: at 23:00 the next edge is 06:00.
        assertEquals(7 * 60, minutesUntilBoundary(23 * 60, 22 * 60, 6 * 60))
        // No window: a single period covers the whole day.
        assertEquals(MINUTES_PER_DAY, minutesUntilBoundary(12 * 60, 9 * 60, 9 * 60))
    }
}
