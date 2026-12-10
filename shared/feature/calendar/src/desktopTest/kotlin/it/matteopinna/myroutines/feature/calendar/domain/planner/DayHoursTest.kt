package it.matteopinna.myroutines.feature.calendar.domain.planner

import kotlinx.datetime.LocalTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class DayHoursTest {
    @Test
    fun restBeforeMidnightCoversEveningAndMorning() {
        val rest = Rest(bed = LocalTime(23, 0), wake = LocalTime(7, 0))
        assertEquals(listOf(0..420, 1380..1440), rest.ranges())
    }

    @Test
    fun restAfterMidnightIsOneStretch() {
        assertEquals(listOf(30..420), Rest(bed = LocalTime(0, 30), wake = LocalTime(7, 0)).ranges())
    }

    @Test
    fun restAtMidnightLeavesOnlyTheMorning() {
        assertEquals(listOf(0..420), Rest(bed = LocalTime(0, 0), wake = LocalTime(7, 0)).ranges())
        assertEquals(emptyList(), Rest(bed = LocalTime(7, 0), wake = LocalTime(7, 0)).ranges())
    }

    @Test
    fun storedValuesSurviveAndBrokenOnesAreIgnored() {
        val hours = DayHours(LocalTime(9, 15), LocalTime(18, 0))
        assertEquals(hours, DayHours.decode(hours.encode()))
        assertNull(DayHours.decode("600,540"))
        assertNull(DayHours.decode("x"))
        assertNull(Rest.decode("1440,10"))
        assertNull(Rest.decode(null))
    }
}
