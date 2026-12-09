package it.matteopinna.myroutines.core.calendar

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class GoogleEventColorsTest {
    @Test
    fun everyColorMapsBackToItself() {
        GoogleEventColors.all.forEach { assertEquals(it.id, GoogleEventColors.idFor(it.argb)) }
    }

    @Test
    fun zeroMeansTheCalendarColor() {
        assertNull(GoogleEventColors.idFor(0))
        assertEquals(0, GoogleEventColors.argbOf(null))
        assertEquals(0, GoogleEventColors.argbOf("99"))
    }

    @Test
    fun aNearbyShadeTakesTheClosestColor() {
        // A slightly different red is still Pomodoro, a light blue is Pavone.
        assertEquals("11", GoogleEventColors.idFor(0xFFC62828.toInt()))
        assertEquals("7", GoogleEventColors.idFor(0xFF29B6F6.toInt()))
    }

    @Test
    fun elevenDistinctColors() {
        assertEquals(
            11,
            GoogleEventColors.all
                .map { it.id }
                .toSet()
                .size,
        )
        assertEquals(
            11,
            GoogleEventColors.all
                .map { it.argb }
                .toSet()
                .size,
        )
    }
}
