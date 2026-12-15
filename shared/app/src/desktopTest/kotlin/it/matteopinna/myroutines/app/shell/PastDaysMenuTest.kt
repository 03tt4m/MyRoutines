package it.matteopinna.myroutines.app.shell

import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals

class PastDaysMenuTest {
    @Test
    fun lastSevenDaysNearestFirst() {
        val days = pastDays(LocalDate(2026, 12, 15))
        assertEquals(7, days.size)
        assertEquals(LocalDate(2026, 12, 14), days.first())
        assertEquals(LocalDate(2026, 12, 8), days.last())
    }
}
