package it.matteopinna.myroutines.feature.routines.presentation

import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals

class ExcludedPeriodsTest {
    private fun day(day: Int) = LocalDate(2026, 12, day)

    @Test
    fun daysThatFollowEachOtherAreOnePeriod() {
        val periods = excludedPeriods(setOf(day(26), day(24), day(25), day(31), LocalDate(2027, 1, 1), day(2)))

        assertEquals(listOf(1, 3, 2), periods.map { it.size })
        assertEquals(day(24), periods[1].first())
    }

    @Test
    fun theMonthStartsOnItsWeekdayAndFillsWholeWeeks() {
        // 1 December 2026 is a Tuesday.
        val cells = monthCells(day(1))

        assertEquals(35, cells.size)
        assertEquals(null, cells.first())
        assertEquals(day(1), cells[1])
        assertEquals(31, cells.filterNotNull().size)
    }
}
