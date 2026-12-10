package it.matteopinna.myroutines.feature.calendar.domain.planner

import kotlinx.datetime.LocalDate
import kotlinx.datetime.daysUntil
import kotlin.math.roundToInt

/**
 * How much each group of factors weighs in the Planner score (percent, 100 = neutral). The groups
 * are the ones the user can tune in Impostazioni > Planner: deadlines, priority, goals, and fit
 * (context and energy). With the default every factor keeps its base points.
 */
data class ScoreWeights(
    val deadlines: Int = 100,
    val priority: Int = 100,
    val goals: Int = 100,
    val fit: Int = 100,
) {
    fun encode(): String =
        listOf(deadlines, priority, goals, fit).joinToString(",")

    companion object {
        fun decode(value: String?): ScoreWeights? {
            val parts = value?.split(',')?.mapNotNull { it.toIntOrNull() } ?: return null
            if (parts.size != WEIGHT_PARTS) return null
            val (deadlines, priority, goals, fit) = parts
            return ScoreWeights(deadlines, priority, goals, fit)
        }
    }
}

/** Predefined scoring styles; [CUSTOM] means the user moved a slider away from a preset. */
enum class PlannerStyle(
    val weights: ScoreWeights,
) {
    BALANCED(ScoreWeights()),
    DEADLINE_FIRST(ScoreWeights(deadlines = 150, priority = 100, goals = 60, fit = 100)),
    GOALS_FIRST(ScoreWeights(deadlines = 80, priority = 100, goals = 200, fit = 100)),
    CUSTOM(ScoreWeights()),
    ;

    companion object {
        fun fromWeights(weights: ScoreWeights): PlannerStyle =
            when {
                weights == BALANCED.weights -> BALANCED
                weights == DEADLINE_FIRST.weights -> DEADLINE_FIRST
                weights == GOALS_FIRST.weights -> GOALS_FIRST
                else -> CUSTOM
            }
    }
}

/** Planner score (spec §7): separate from the manual priority, which is only one of its factors. */
object PlannerScoring {
    fun score(
        candidate: Candidate,
        day: LocalDate,
        situation: DaySituation = DaySituation.NONE,
        weights: ScoreWeights = ScoreWeights(),
    ): Scored {
        val factors = mutableListOf<Factor>()
        // Deadlines group.
        candidate.dueDate?.let { due ->
            val days = day.daysUntil(due)
            dueFactor(days, weights)?.let { factors += it }
            if (candidate.hardDeadline && days <= SOON_DAYS) {
                factors += weightedFactor(Reason.HARD_DEADLINE, HARD_DEADLINE_POINTS, weights.deadlines)
            }
        }
        candidate.plannedDate?.let { planned ->
            when {
                planned == day -> {
                    factors +=
                        weightedFactor(Reason.PLANNED_TODAY, PLANNED_TODAY_POINTS, weights.deadlines)
                }

                planned < day -> {
                    factors +=
                        weightedFactor(Reason.PLANNED_EARLIER, PLANNED_EARLIER_POINTS, weights.deadlines)
                }
            }
        }
        if (candidate.preferredDate == day) {
            factors += weightedFactor(Reason.PREFERRED_TODAY, PREFERRED_TODAY_POINTS, weights.deadlines)
        }
        factors += effort(candidate, weights)
        // Goals group.
        candidate.goal?.let { goal ->
            factors +=
                if (goal.offTrack) {
                    weightedFactor(Reason.GOAL_OFF_TRACK, GOAL_OFF_TRACK_POINTS, weights.goals, goal.title)
                } else {
                    weightedFactor(Reason.GOAL_AT_RISK, GOAL_AT_RISK_POINTS, weights.goals, goal.title)
                }
        }
        when (candidate.tier) {
            PlanTier.ESSENTIAL -> factors += weightedFactor(Reason.ESSENTIAL, ESSENTIAL_POINTS, weights.priority)
            PlanTier.OPTIONAL -> factors += weightedFactor(Reason.OPTIONAL, OPTIONAL_PENALTY, weights.priority)
            PlanTier.TARGET -> Unit
        }
        // Fit group (context and energy).
        factors += fit(candidate, situation, weights.fit)
        return Scored(candidate, factors)
    }

    /** Priority group: what the user said about it, what is already begun and what it unblocks. */
    private fun effort(candidate: Candidate, weights: ScoreWeights): List<Factor> =
        buildList {
            val weight = weights.priority
            if (candidate.asap) add(weightedFactor(Reason.ASAP, ASAP_POINTS, weight))
            if (candidate.priority > 0) {
                add(weightedFactor(Reason.PRIORITY, candidate.priority * POINTS_PER_PRIORITY, weight))
            }
            if (candidate.inProgress) add(weightedFactor(Reason.IN_PROGRESS, IN_PROGRESS_POINTS, weight))
            if (candidate.unblocks > 0) add(weightedFactor(Reason.UNBLOCKS, UNBLOCKS_POINTS, weight))
        }

    /** How close the deadline is; null when it is more than a week away. */
    private fun dueFactor(days: Int, weights: ScoreWeights): Factor? {
        val (reason, points) =
            when {
                days < 0 -> Reason.OVERDUE to minOf(OVERDUE_MAX, OVERDUE_BASE + OVERDUE_PER_DAY * -days)
                days == 0 -> Reason.DUE_TODAY to DUE_TODAY_POINTS
                days <= SOON_DAYS -> Reason.DUE_SOON to SOON_POINTS - SOON_STEP * (days - 1)
                days <= WEEK_DAYS -> Reason.DUE_THIS_WEEK to WEEK_POINTS
                else -> return null
            }
        return weightedFactor(reason, points, weights.deadlines)
    }

    /** A factor whose base points are scaled by [weightPercent] and rounded to the nearest integer. */
    private fun weightedFactor(reason: Reason, basePoints: Int, weightPercent: Int, detail: String? = null): Factor {
        val weighted = (basePoints * weightPercent / 100.0).roundToInt()
        return Factor(reason, weighted, detail)
    }

    /**
     * Context and energy (spec §7 scoring): a task for where the user is today goes up, one for somewhere
     * else goes down but stays visible; a task that takes more energy than the user has goes down by step,
     * one that takes the same goes up a little. A lighter task on a strong day is neither.
     */
    private fun fit(candidate: Candidate, situation: DaySituation, fitWeight: Int): List<Factor> =
        buildList {
            val context = candidate.context
            if (context != null && situation.contexts.isNotEmpty()) {
                add(
                    if (context in situation.contexts) {
                        weightedFactor(Reason.CONTEXT_HERE, CONTEXT_HERE_POINTS, fitWeight)
                    } else {
                        weightedFactor(Reason.CONTEXT_ELSEWHERE, CONTEXT_ELSEWHERE_POINTS, fitWeight)
                    },
                )
            }
            val needed = candidate.energy
            val available = situation.energy
            if (needed != null && available != null) {
                val gap = needed.ordinal - available.ordinal
                when {
                    gap == 0 -> add(weightedFactor(Reason.ENERGY_FITS, ENERGY_FITS_POINTS, fitWeight))
                    gap > 0 -> add(weightedFactor(Reason.ENERGY_TOO_HIGH, ENERGY_STEP_POINTS * gap, fitWeight))
                }
            }
        }

    private const val CONTEXT_HERE_POINTS = 10
    private const val CONTEXT_ELSEWHERE_POINTS = -30
    private const val ENERGY_FITS_POINTS = 10
    private const val ENERGY_STEP_POINTS = -15
}

/** A block of the proposed plan. Times are minutes after midnight. */
data class ProposedBlock(
    val scored: Scored,
    val startMinute: Int,
    val endMinute: Int,
    /** Ends after the task's hard deadline: there was no room before it. */
    val late: Boolean = false,
)

data class DayPlan(
    val blocks: List<ProposedBlock>,
    /** Candidates left out, best first. */
    val left: List<Scored>,
    val freeMinutes: Int,
    val capacityMinutes: Int,
    val defaultMinutes: Int,
) {
    val plannedMinutes: Int get() = blocks.sumOf { it.endMinute - it.startMinute }

    /** Minutes missing to fit what belongs to today (spec §7 overload). */
    val deficitMinutes: Int get() =
        left.filter { it.wantedToday }.sumOf { it.candidate.plannedLength ?: defaultMinutes }

    val essentialLeft: List<Scored> get() = left.filter { it.candidate.tier == PlanTier.ESSENTIAL }
}
