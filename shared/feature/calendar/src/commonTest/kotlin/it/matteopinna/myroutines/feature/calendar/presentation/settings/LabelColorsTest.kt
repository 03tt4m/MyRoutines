package it.matteopinna.myroutines.feature.calendar.presentation.settings

import it.matteopinna.myroutines.core.calendar.CalendarLabel
import it.matteopinna.myroutines.core.calendar.CalendarLabelPalette
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class LabelColorsTest {
    private val used = CalendarLabelPalette.colors.first()
    private val labels = listOf(CalendarLabel("1", "", 0xFF010203.toInt()), CalendarLabel("2", "Scadenze", used))

    @Test
    fun namedLabelsKeepTheirPlaceAndAreSearched() {
        assertEquals(listOf(1), namedLabels(labels).map { it.index })
        assertEquals(listOf(1), namedLabels(labels, "scad").map { it.index })
        assertEquals(emptyList(), namedLabels(labels, "turni"))
    }

    @Test
    fun unnamedColoursAreTheCalendarsOwnAndTheFreeOnes() {
        val others = unnamedColors(labels)

        assertEquals(0, others.first().index)
        assertEquals(CalendarLabelPalette.colors.size, others.size)
        assertEquals(false, others.any { it.color == used })
    }

    @Test
    fun aColourCodeGoesBothWays() {
        assertEquals("#1A73E8", colorCode(0xFF1A73E8.toInt()))
        assertEquals(0xFF1A73E8.toInt(), parseColorCode(" 1a73e8 "))
        assertNull(parseColorCode("#12345"))
        assertNull(parseColorCode("-12345"))
    }
}
