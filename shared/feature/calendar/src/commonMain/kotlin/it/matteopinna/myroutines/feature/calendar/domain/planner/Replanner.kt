package it.matteopinna.myroutines.feature.calendar.domain.planner

import kotlinx.datetime.LocalDate

/** One of the next days, as the Planner would see it: commitments and the tasks that already belong to it. */
data class UpcomingDay(
    val day: LocalDate,
    val busy: List<IntRange>,
    val tasks: List<Candidate>,
)

/** Where a late task could go; null when none of the next days has room for it. */
data class ProposedMove(
    val candidate: Candidate,
    val day: LocalDate?,
)

/**
 * Replanning proposal for late work (spec §3 Overdue, §7 Replanning): the late tasks that do not fit
 * today go, best first, to the first of the next days where the Planner would still fit them without
 * pushing out what already belongs to that day. Nothing is written: the user applies the proposal.
 */
object Replanner {
    const val DAYS_AHEAD = 7

    /** Late means a passed deadline or a planned day already gone. */
    fun isLate(scored: Scored): Boolean =
        scored.factors.any {
            it.reason == Reason.OVERDUE ||
                it.reason == Reason.PLANNED_EARLIER
        }

    fun spread(
        late: List<Scored>,
        days: List<UpcomingDay>,
        availability: Availability,
        weights: ScoreWeights = ScoreWeights(),
    ): List<ProposedMove> {
        val added = days.associate { it.day to mutableListOf<Candidate>() }
        return late.map { scored ->
            val target =
                days.firstOrNull { upcoming ->
                    val moved = scored.candidate.movedTo(upcoming.day)
                    scored.candidate.hasStartedBy(upcoming.day) &&
                        fits(upcoming, added.getValue(upcoming.day) + moved, availability, weights)
                }
            target?.let { added.getValue(it.day) += scored.candidate.movedTo(it.day) }
            ProposedMove(scored.candidate, target?.day)
        }
    }

    /** As it would weigh on [day]; moving it never changes a hard deadline, so that is left out here. */
    private fun Candidate.movedTo(day: LocalDate) = copy(dueDate = day, plannedDate = day, hardDeadline = false)

    /** True when the day's own tasks and [extra] all get a block, so nothing that was planned is pushed out. */
    private fun fits(
        upcoming: UpcomingDay,
        extra: List<Candidate>,
        availability: Availability,
        weights: ScoreWeights,
    ): Boolean {
        val scored = (upcoming.tasks + extra).map { PlannerScoring.score(it, upcoming.day, weights = weights) }
        val planned =
            DayPlanner.plan(availability, 0, upcoming.busy, scored, day = upcoming.day).blocks.mapTo(mutableSetOf()) {
                it.scored.candidate.id
            }
        val before =
            DayPlanner.plan(
                availability,
                0,
                upcoming.busy,
                upcoming.tasks.map {
                    PlannerScoring.score(it, upcoming.day, weights = weights)
                },
                day = upcoming.day,
            )
        val kept = before.blocks.all { it.scored.candidate.id in planned }
        return kept && extra.all { it.id in planned }
    }
}
