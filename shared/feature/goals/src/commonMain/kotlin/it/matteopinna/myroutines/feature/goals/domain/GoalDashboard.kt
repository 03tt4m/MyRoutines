package it.matteopinna.myroutines.feature.goals.domain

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
    ;

    /** Whether the block has something to say for [kind]. */
    fun appliesTo(kind: GoalKind): Boolean =
        when (this) {
            FORECAST -> kind != GoalKind.COMPOUND && kind != GoalKind.CONSISTENCY
            TREND, PERIODS, ENTRIES -> kind != GoalKind.COMPOUND
            SUBGOALS -> kind == GoalKind.COMPOUND
            LINKS -> kind.usesLinks
            MILESTONES, EVENTS -> true
        }
}

/** Ready-made layouts: everything, or only what tells where the goal stands and what comes next. */
enum class GoalDashboardPreset(
    val hidden: Set<GoalWidget>,
) {
    FULL(emptySet()),
    ESSENTIAL(setOf(GoalWidget.TREND, GoalWidget.PERIODS, GoalWidget.LINKS, GoalWidget.ENTRIES, GoalWidget.EVENTS)),
}

/** Order of every block plus the ones switched off; one layout for all goals, shared across devices. */
data class GoalDashboard(
    val order: List<GoalWidget> = GoalWidget.entries,
    val hidden: Set<GoalWidget> = emptySet(),
) {
    /** Blocks to draw for [kind], in order. */
    fun visibleFor(kind: GoalKind): List<GoalWidget> = order.filter { it !in hidden && it.appliesTo(kind) }

    /** The preset this layout matches, if any (the order must be the default one). */
    val preset: GoalDashboardPreset?
        get() = GoalDashboardPreset.entries.firstOrNull { order == GoalWidget.entries && hidden == it.hidden }

    fun toggled(widget: GoalWidget): GoalDashboard =
        copy(hidden = if (widget in hidden) hidden - widget else hidden + widget)

    /** Moves [widget] one place up ([delta] < 0) or down; stays put at the edges. */
    fun moved(widget: GoalWidget, delta: Int): GoalDashboard {
        val from = order.indexOf(widget)
        val to = (from + delta).coerceIn(0, order.lastIndex)
        if (from < 0 || from == to) return this
        return copy(order = order.toMutableList().apply { add(to, removeAt(from)) })
    }

    fun encodeOrder(): String = order.joinToString(SEPARATOR) { it.name }

    fun encodeHidden(): String = hidden.sortedBy { it.ordinal }.joinToString(SEPARATOR) { it.name }

    companion object {
        private const val SEPARATOR = ","

        fun of(preset: GoalDashboardPreset): GoalDashboard = GoalDashboard(hidden = preset.hidden)

        /** Unknown names are ignored; blocks missing from the stored order (added later) go last. */
        fun decode(order: String?, hidden: String?): GoalDashboard =
            GoalDashboard(
                order = (order.widgets() + GoalWidget.entries).distinct(),
                hidden = hidden.widgets().toSet(),
            )

        private fun String?.widgets(): List<GoalWidget> =
            this
                ?.split(SEPARATOR)
                ?.mapNotNull { name -> GoalWidget.entries.firstOrNull { it.name == name.trim() } }
                .orEmpty()
    }
}

/** Where the layout is kept. */
interface GoalDashboardStore {
    fun observe(): Flow<GoalDashboard>

    suspend fun save(dashboard: GoalDashboard)
}
