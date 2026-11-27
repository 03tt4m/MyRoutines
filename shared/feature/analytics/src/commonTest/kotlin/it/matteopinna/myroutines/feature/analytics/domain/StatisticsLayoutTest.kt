package it.matteopinna.myroutines.feature.analytics.domain

import it.matteopinna.myroutines.core.layout.SectionLayout
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class StatisticsLayoutTest {
    @Test
    fun defaultLayoutKeepsTheOriginalOrder() {
        val default = SectionLayout(StatisticsSection.entries)
        assertEquals(StatisticsPreset.FULL, StatisticsPreset.of(default))
        assertEquals(StatisticsSection.entries, default.visible)
    }

    @Test
    fun essentialKeepsWhatHelpsDecide() {
        val essential = StatisticsPreset.ESSENTIAL.layout()
        assertEquals(StatisticsPreset.ESSENTIAL, StatisticsPreset.of(essential))
        assertEquals(
            listOf(
                StatisticsSection.INSIGHTS,
                StatisticsSection.BREAKDOWN,
                StatisticsSection.PLAN,
                StatisticsSection.GOALS,
            ),
            essential.visible,
        )
        assertNull(StatisticsPreset.of(essential.moved(StatisticsSection.GOALS, -1)))
    }
}
