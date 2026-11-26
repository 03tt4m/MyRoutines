package it.matteopinna.myroutines.feature.tasks.presentation

import it.matteopinna.myroutines.feature.tasks.presentation.common.shortDateLabel
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals

class DateLabelsTest {
    private val today = LocalDate(2026, 11, 26)

    @Test
    fun relativeDays() {
        assertEquals("oggi", shortDateLabel(today, today))
        assertEquals("domani", shortDateLabel(LocalDate(2026, 11, 27), today))
        assertEquals("ieri", shortDateLabel(LocalDate(2026, 11, 25), today))
    }

    @Test
    fun yearOnlyWhenDifferent() {
        assertEquals("3 dic", shortDateLabel(LocalDate(2026, 12, 3), today))
        assertEquals("3 gen 2027", shortDateLabel(LocalDate(2027, 1, 3), today))
    }
}
