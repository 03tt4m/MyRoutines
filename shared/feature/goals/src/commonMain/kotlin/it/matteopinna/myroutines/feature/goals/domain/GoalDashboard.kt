package it.matteopinna.myroutines.feature.goals.domain

import it.matteopinna.myroutines.core.layout.SectionLayout
import kotlinx.coroutines.flow.Flow

/**
 * Blocks of a goal's page below the progress card (spec §9, dashboard widgets). Progress always stays on top:
 * it holds the risk and the proposals. A block that does not apply to a goal's kind is skipped whatever the layout.
 */
enum class GoalWidget {
    FORECAST,
    TREND,
    PERIODS,
    SUBGOALS,
    MILESTONES,
    LINKS,
    ENTRIES,
    EVENTS,
    NOTES,
    PACE,
    LEVELS,
    ;

    /** Whether the block has something to say for [kind]. */
    fun appliesTo(kind: GoalKind): Boolean =
        when (this) {
            FORECAST -> kind != GoalKind.COMPOUND && kind != GoalKind.CONSISTENCY
            PACE -> kind != GoalKind.COMPOUND && kind != GoalKind.CONSISTENCY
            LEVELS -> kind != GoalKind.COMPOUND && kind != GoalKind.OUTCOME
            TREND, PERIODS, ENTRIES -> kind != GoalKind.COMPOUND
            SUBGOALS -> kind == GoalKind.COMPOUND
            LINKS -> kind.usesLinks
            MILESTONES, EVENTS, NOTES -> true
        }
}

/** Ready-made layouts: everything, or only what tells where the goal stands and what comes next. */
enum class GoalDashboardPreset(
    val hidden: Set<GoalWidget>,
) {
    FULL(emptySet()),
    ESSENTIAL(
        setOf(
            GoalWidget.TREND,
            GoalWidget.PERIODS,
            GoalWidget.LINKS,
            GoalWidget.ENTRIES,
            GoalWidget.EVENTS,
            GoalWidget.NOTES,
            GoalWidget.PACE,
            GoalWidget.LEVELS,
        ),
    ),
}

/** Order of every block plus the ones switched off; one layout for all goals, shared across devices. */
data class GoalDashboard(
    val layout: SectionLayout<GoalWidget> = SectionLayout(GoalWidget.entries),
) {
    val order: List<GoalWidget> get() = layout.order
    val hidden: Set<GoalWidget> get() = layout.hidden

    /** Blocks to draw for [kind], in order. */
    fun visibleFor(kind: GoalKind): List<GoalWidget> = layout.visible.filter { it.appliesTo(kind) }

    /** The preset this layout matches, if any (the order must be the default one). */
    val preset: GoalDashboardPreset?
        get() = GoalDashboardPreset.entries.firstOrNull { layout.matches(GoalWidget.entries, it.hidden) }

    fun toggled(widget: GoalWidget): GoalDashboard = GoalDashboard(layout.toggled(widget))

    fun moved(widget: GoalWidget, delta: Int): GoalDashboard = GoalDashboard(layout.moved(widget, delta))

    companion object {
        fun of(preset: GoalDashboardPreset): GoalDashboard =
            GoalDashboard(SectionLayout(GoalWidget.entries, preset.hidden))

        fun decode(order: String?, hidden: String?): GoalDashboard =
            GoalDashboard(SectionLayout.decode(GoalWidget.entries, order, hidden))
    }
}

/** Where the layout is kept. */
interface GoalDashboardStore {
    /** The shared layout, used by every goal without its own. */
    fun observe(): Flow<GoalDashboard>

    /** The effective layout for [goalId]: its own override, or the shared one. */
    fun observeFor(goalId: String): Flow<GoalDashboard>

    /** The override of [goalId], or null when it follows the shared layout. */
    fun observeOverride(goalId: String): Flow<GoalDashboard?>

    suspend fun save(dashboard: GoalDashboard)

    /** Saves a layout for [goalId] only (spec §9 "different layouts per goal"). */
    suspend fun saveFor(goalId: String, dashboard: GoalDashboard)

    /** Drops [goalId]'s override so it follows the shared layout again. */
    suspend fun clearOverride(goalId: String)
}
