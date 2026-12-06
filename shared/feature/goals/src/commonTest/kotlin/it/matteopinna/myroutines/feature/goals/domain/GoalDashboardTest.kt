package it.matteopinna.myroutines.feature.goals.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class GoalDashboardTest {
    @Test
    fun defaultLayoutKeepsTheBlocksEachKindHadBefore() {
        val default = GoalDashboard()
        assertEquals(
            listOf(GoalWidget.SUBGOALS, GoalWidget.MILESTONES, GoalWidget.EVENTS, GoalWidget.NOTES),
            default.visibleFor(GoalKind.COMPOUND),
        )
        assertEquals(
            listOf(
                GoalWidget.TREND,
                GoalWidget.PERIODS,
                GoalWidget.MILESTONES,
                GoalWidget.LINKS,
                GoalWidget.ENTRIES,
                GoalWidget.EVENTS,
                GoalWidget.NOTES,
                GoalWidget.LEVELS,
            ),
            default.visibleFor(GoalKind.CONSISTENCY),
        )
        assertEquals(
            listOf(
                GoalWidget.FORECAST,
                GoalWidget.TREND,
                GoalWidget.PERIODS,
                GoalWidget.MILESTONES,
                GoalWidget.ENTRIES,
                GoalWidget.EVENTS,
                GoalWidget.NOTES,
                GoalWidget.PACE,
            ),
            default.visibleFor(GoalKind.OUTCOME),
        )
        assertEquals(GoalWidget.entries - GoalWidget.SUBGOALS, default.visibleFor(GoalKind.TIME))
    }

    @Test
    fun hiddenAndMovedBlocksFollowTheLayout() {
        val layout =
            GoalDashboard()
                .toggled(GoalWidget.TREND)
                .moved(GoalWidget.MILESTONES, -5)
                .moved(GoalWidget.EVENTS, 3)
        assertEquals(GoalWidget.MILESTONES, layout.order.first())
        assertEquals(GoalWidget.EVENTS, layout.order.last())
        assertEquals(
            listOf(GoalWidget.MILESTONES, GoalWidget.FORECAST, GoalWidget.PERIODS),
            layout.visibleFor(GoalKind.TIME).take(3),
        )
        assertEquals(
            GoalDashboard(),
            GoalDashboard(layout.toggled(GoalWidget.TREND).layout.copy(order = GoalWidget.entries)),
        )
    }

    @Test
    fun encodedLayoutReadsBackAndToleratesChanges() {
        val layout = GoalDashboard().moved(GoalWidget.LINKS, -2).toggled(GoalWidget.ENTRIES)
        assertEquals(layout, GoalDashboard.decode(layout.layout.encodeOrder(), layout.layout.encodeHidden()))
        assertEquals(GoalDashboard(), GoalDashboard.decode(null, null))

        val old = GoalDashboard.decode("EVENTS,GONE,FORECAST", "GONE,TREND")
        assertEquals(listOf(GoalWidget.EVENTS, GoalWidget.FORECAST, GoalWidget.TREND), old.order.take(3))
        assertEquals(GoalWidget.entries.size, old.order.size)
        assertEquals(setOf(GoalWidget.TREND), old.hidden)
    }

    @Test
    fun presetsAreRecognisedOnlyWithTheDefaultOrder() {
        assertEquals(GoalDashboardPreset.FULL, GoalDashboard().preset)
        val essential = GoalDashboard.of(GoalDashboardPreset.ESSENTIAL)
        assertEquals(GoalDashboardPreset.ESSENTIAL, essential.preset)
        assertEquals(
            listOf(GoalWidget.FORECAST, GoalWidget.MILESTONES),
            essential.visibleFor(GoalKind.TIME),
        )
        assertNull(essential.moved(GoalWidget.EVENTS, -1).preset)
        assertNull(GoalDashboard().toggled(GoalWidget.EVENTS).preset)
    }
}
