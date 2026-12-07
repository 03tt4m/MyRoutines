package it.matteopinna.myroutines.feature.analytics.domain

import it.matteopinna.myroutines.core.layout.SectionLayout
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

/**
 * Blocks of the Statistics page below the summary tiles (spec §10, modular dashboard). The tiles stay on top:
 * they are the simple view the page starts from. A block with no data for the period is skipped anyway.
 */
enum class StatisticsSection {
    INSIGHTS,
    TIMELINE,
    BREAKDOWN,
    HEATMAP,
    FOCUS,
    PLAN,
    ROUTINES,
    GOALS,
    REVIEWS,
}

/** Ready-made layouts: everything, or only what helps decide the next days. */
enum class StatisticsPreset(
    val hidden: Set<StatisticsSection>,
) {
    FULL(emptySet()),
    ESSENTIAL(
        setOf(
            StatisticsSection.TIMELINE,
            StatisticsSection.HEATMAP,
            StatisticsSection.FOCUS,
            StatisticsSection.ROUTINES,
            StatisticsSection.REVIEWS,
        ),
    ),
    ;

    fun layout(): SectionLayout<StatisticsSection> = SectionLayout(StatisticsSection.entries, hidden)

    companion object {
        fun of(layout: SectionLayout<StatisticsSection>): StatisticsPreset? =
            entries.firstOrNull { layout.matches(StatisticsSection.entries, it.hidden) }
    }
}

/** Where the layout is kept; shared across devices like the other page layouts. */
interface StatisticsLayoutStore {
    /** Whether time covered by two activities counts once. */
    fun observeCountOnce(): Flow<Boolean> = flowOf(false)

    suspend fun setCountOnce(value: Boolean) {}

    /** Whether the points are shown; off unless switched on. */
    fun observeGamification(): Flow<Boolean> = flowOf(false)

    fun observe(): Flow<SectionLayout<StatisticsSection>>

    suspend fun save(layout: SectionLayout<StatisticsSection>)
}
