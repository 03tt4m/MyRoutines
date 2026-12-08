package it.matteopinna.myroutines.feature.goals.domain

import kotlinx.datetime.LocalDate

/** The highest level reached. */
enum class Reached {
    NONE,
    MINIMUM,
    TARGET,
    IDEAL,
    BONUS,
}

enum class Confidence {
    LOW,
    MEDIUM,
    HIGH,
}

/**
 * How the goal is doing. DONE: target reached. NO_DATA: nothing feeds it yet. TOO_EARLY: too few days to judge.
 * OPEN_ENDED: no end to project to. INACTIVE: paused or closed.
 */
enum class RiskLevel {
    DONE,
    ON_TRACK,
    AT_RISK,
    OFF_TRACK,
    TOO_EARLY,
    OPEN_ENDED,
    NO_DATA,
    INACTIVE,
}

/** Why the goal has its [RiskLevel]: each one is shown as a sentence, so the judgement is never a black box. */
sealed interface RiskReason {
    data class Projection(
        val projected: Double,
        val target: Double,
    ) : RiskReason

    data class PaceGap(
        val currentPerDay: Double,
        val neededPerDay: Double,
    ) : RiskReason

    data class Idle(
        val days: Int,
    ) : RiskReason

    data class HitRate(
        val hits: Int,
        val periods: Int,
    ) : RiskReason

    data class Overdue(
        val dueDate: LocalDate,
    ) : RiskReason

    data object Reached : RiskReason

    data object NothingLinked : RiskReason

    /** A compound goal without subgoals yet. */
    data object NoSubgoals : RiskReason

    /** Subgoals of a compound goal that are at risk or off track. */
    data class SubgoalsBehind(
        val count: Int,
    ) : RiskReason

    /** A streak that stopped: the last active day was [since] days ago. */
    data class StreakBroken(
        val since: Int,
    ) : RiskReason
}

/** Changes the user may apply. Nothing changes until they do (spec C7: no unauthorized target changes). */
sealed interface Proposal {
    data class KeepPace(
        val neededPerDay: Double,
    ) : Proposal

    data class LowerTarget(
        val to: Double,
    ) : Proposal

    data class MoveDeadline(
        val to: LocalDate,
    ) : Proposal

    data object MarkCompleted : Proposal

    data object AddLinks : Proposal
}

data class Forecast(
    val elapsedDays: Int,
    /** Days after today until the end; null without end. */
    val daysLeft: Int?,
    val pacePerDay: Double,
    /** Expected value at the end at the current pace; null without end. */
    val projected: Double?,
    /** Needed per day, today included, to reach the target; null when reached or without end. */
    val neededPerDay: Double?,
    /** When the target would be reached at the current pace; null when reached or never. */
    val expectedDate: LocalDate?,
    val confidence: Confidence,
)

data class Risk(
    val level: RiskLevel,
    val reasons: List<RiskReason> = emptyList(),
    val proposals: List<Proposal> = emptyList(),
)

data class DailyValue(
    val day: LocalDate,
    val value: Double,
)

data class PeriodResult(
    val window: GoalWindow,
    val value: Double,
    val reached: Reached,
)

data class MilestoneStatus(
    val milestone: Milestone,
    val reached: Boolean,
    val reachedOn: LocalDate?,
    val overdue: Boolean,
    /** Title of the milestone this one is still waiting for. */
    val waitingFor: String? = null,
)

data class GoalStatus(
    val data: GoalData,
    val window: GoalWindow,
    val value: Double,
    val reached: Reached,
    /** The window's days up to today, oldest first, at most [GoalEvaluator.TREND_DAYS]. */
    val trend: List<DailyValue>,
    val forecast: Forecast?,
    val risk: Risk,
    /** Previous periods, latest first. Empty for goals without period. */
    val history: List<PeriodResult>,
    val milestones: List<MilestoneStatus>,
    val lastActive: LocalDate?,
    /**
     * The levels [value] is measured against. The goal's own ones, except for an outcome, where progress is
     * the distance covered from the start: 80 kg towards 75 kg is a target of 5.
     */
    val levels: Levels = data.goal.levels,
    /** The latest measurement of an outcome goal, null before the first one and for the other kinds. */
    val measured: Double? = null,
    /** Subgoals of a compound goal, evaluated. */
    val subgoals: List<GoalStatus> = emptyList(),
    /** The conditions of a [GoalKind.RULES] goal, each with where it stands. */
    val checks: List<RuleCheck> = emptyList(),
) {
    /** The value went past the maximum the goal asks not to exceed (ADR 0025). */
    val overMaximum: Boolean get() = levels.maximum?.let { value > it } == true

    val goal: Goal get() = data.goal
    val fraction: Float get() = (value / levels.target).coerceIn(0.0, 1.0).toFloat()
}
