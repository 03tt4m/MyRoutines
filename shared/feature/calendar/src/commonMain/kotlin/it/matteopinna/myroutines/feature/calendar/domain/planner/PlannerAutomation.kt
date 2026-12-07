package it.matteopinna.myroutines.feature.calendar.domain.planner

/** How much the Planner does by itself with the plan of today (spec §7 and E2, ADR 0045). */
enum class PlannerAutomation {
    /** Nothing until the user opens the proposal and applies it. */
    MANUAL,

    /** Offers the plan once a day. */
    ASSISTED,

    /** Writes the plan by itself when everything fits; asks when something would be left out. */
    SEMI_AUTOMATIC,

    /** Writes the plan by itself. */
    AUTOMATIC,
    ;

    /** [fits]: every task found a place. [untouched]: no Planner block is there yet for today. */
    fun appliesByItself(fits: Boolean, untouched: Boolean): Boolean =
        untouched && (this == AUTOMATIC || (this == SEMI_AUTOMATIC && fits))

    companion object {
        /** [stored] wins; before it existed there was only the switch "propose every morning". */
        fun of(stored: String?, proposeEveryMorning: Boolean): PlannerAutomation =
            entries.firstOrNull { it.name == stored } ?: if (proposeEveryMorning) ASSISTED else MANUAL
    }
}
