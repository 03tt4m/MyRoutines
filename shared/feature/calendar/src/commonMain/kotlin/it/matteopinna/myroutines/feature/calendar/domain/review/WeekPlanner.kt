package it.matteopinna.myroutines.feature.calendar.domain.review

import it.matteopinna.myroutines.feature.calendar.domain.planner.PlanTier
import it.matteopinna.myroutines.feature.calendar.domain.planner.Scored
import kotlinx.datetime.LocalDate

private val LAST_DAY = LocalDate(9999, 12, 31)

/** How much task time a day can take ([capacityMinutes]) and how much is already planned on it. */
data class DayLoad(
    val day: LocalDate,
    val capacityMinutes: Int,
    val plannedMinutes: Int,
) {
    val remainingMinutes: Int get() = capacityMinutes - plannedMinutes
    val overloaded: Boolean get() = plannedMinutes > capacityMinutes
}

data class WeekProposal(
    val assignments: Map<String, LocalDate>,
    /** Tasks that fit no day, best first. */
    val left: List<Scored>,
    val loads: List<DayLoad>,
)

/**
 * Weekly planning (spec §7): spreads unplanned tasks over the days that are left, so the load stays even.
 * Essential tasks go first and may overload a day; tasks with a deadline go no later than it, and none
 * goes before its start. Opportunistic tasks take what is left.
 */
object WeekPlanner {
    fun distribute(
        loads: List<DayLoad>,
        tasks: List<Scored>,
        from: LocalDate,
        defaultMinutes: Int,
    ): WeekProposal {
        val current = loads.associateByTo(linkedMapOf()) { it.day }
        val assignments = linkedMapOf<String, LocalDate>()
        val left = mutableListOf<Scored>()
        val ordered =
            tasks.sortedWith(
                compareBy<Scored>(
                    { it.candidate.fillsLeftoverOnly },
                    { it.candidate.tier.ordinal },
                    { it.candidate.dueDate ?: LAST_DAY },
                    { -it.score },
                    { it.candidate.title },
                ),
            )
        ordered.forEach { scored ->
            val length = scored.candidate.plannedLength ?: defaultMinutes
            val open = current.values.filter { it.day >= from && scored.candidate.hasStartedBy(it.day) }
            val due = scored.candidate.dueDate
            // A deadline already passed leaves only the first open day.
            val eligible =
                when {
                    due == null -> open
                    open.none { it.day <= due } -> open.take(1)
                    else -> open.filter { it.day <= due }
                }
            val roomy = eligible.filter { it.remainingMinutes >= length }
            val target =
                roomy.maxByOrNull { it.remainingMinutes }
                    ?: eligible
                        .takeIf {
                            scored.candidate.tier == PlanTier.ESSENTIAL
                        }?.maxByOrNull { it.remainingMinutes }
            if (target == null) {
                left += scored
            } else {
                assignments[scored.candidate.id] = target.day
                current[target.day] = target.copy(plannedMinutes = target.plannedMinutes + length)
            }
        }
        return WeekProposal(assignments, left.sortedByDescending { it.score }, current.values.toList())
    }
}
