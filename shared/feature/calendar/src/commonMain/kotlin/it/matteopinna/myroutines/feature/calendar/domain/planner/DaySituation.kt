package it.matteopinna.myroutines.feature.calendar.domain.planner

import it.matteopinna.myroutines.core.work.Energy
import it.matteopinna.myroutines.core.work.WorkContext

/**
 * How the user is on a day and where they can be (spec §7 inputs: energy, context). Both are optional:
 * an empty situation changes no score, so the Planner only uses what the user told it (spec §3).
 */
data class DaySituation(
    val energy: Energy? = null,
    val contexts: Set<WorkContext> = emptySet(),
    /** When the day starts for the user: nothing is proposed before. */
    val wakeMinute: Int? = null,
    /** Where the day starts; trips are counted from here. */
    val startPlaceId: String? = null,
) {
    val isSet: Boolean get() = energy != null || contexts.isNotEmpty()

    companion object {
        val NONE = DaySituation()
    }
}

data class Factor(
    val reason: Reason,
    val points: Int,
    /** What the reason refers to, such as the goal's title. */
    val detail: String? = null,
)

data class Scored(
    val candidate: Candidate,
    val factors: List<Factor>,
    /** Where the user put it among the priorities of the day; null leaves it to the score. */
    val rank: Int? = null,
) {
    val score: Int get() = factors.sumOf { it.points }

    /** Things that belong to this day: they count in the overload if they do not fit. */
    val wantedToday: Boolean
        get() =
            candidate.tier == PlanTier.ESSENTIAL ||
                candidate.asap ||
                factors.any { it.reason in TODAY_REASONS }

    private companion object {
        val TODAY_REASONS = setOf(Reason.OVERDUE, Reason.DUE_TODAY, Reason.PLANNED_TODAY, Reason.PLANNED_EARLIER)
    }
}
