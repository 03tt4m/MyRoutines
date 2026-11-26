package it.matteopinna.myroutines.feature.analytics.domain

import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class PeriodTest {
    private val thursday = LocalDate(2026, 11, 26)

    @Test
    fun weekRunsFromMondayToSunday() {
        val week = Period.of(PeriodKind.WEEK, thursday)
        assertEquals(LocalDate(2026, 11, 23), week.start)
        assertEquals(LocalDate(2026, 11, 29), week.end)
        assertEquals(7, week.days)
    }

    @Test
    fun monthQuarterAndYear() {
        assertEquals(LocalDate(2026, 11, 30), Period.of(PeriodKind.MONTH, thursday).end)
        val quarter = Period.of(PeriodKind.QUARTER, thursday)
        assertEquals(LocalDate(2026, 10, 1), quarter.start)
        assertEquals(LocalDate(2026, 12, 31), quarter.end)
        assertEquals(365, Period.of(PeriodKind.YEAR, thursday).days)
    }

    @Test
    fun previousKeepsTheKind() {
        assertEquals(LocalDate(2026, 10, 1), Period.of(PeriodKind.MONTH, thursday).previous().start)
        assertEquals(LocalDate(2026, 10, 31), Period.of(PeriodKind.MONTH, thursday).previous().end)
        assertEquals(LocalDate(2026, 7, 1), Period.of(PeriodKind.QUARTER, thursday).previous().start)
        assertEquals(LocalDate(2026, 11, 16), Period.of(PeriodKind.WEEK, thursday).previous().start)
    }

    @Test
    fun customMovesByItsLength() {
        val custom = Period.custom(LocalDate(2026, 11, 10), LocalDate(2026, 11, 14))
        val before = custom.previous()
        assertEquals(LocalDate(2026, 11, 5), before.start)
        assertEquals(LocalDate(2026, 11, 9), before.end)
    }

    @Test
    fun customSwapsReversedDates() {
        val custom = Period.custom(LocalDate(2026, 11, 14), LocalDate(2026, 11, 10))
        assertTrue(custom.start < custom.end)
    }
}
