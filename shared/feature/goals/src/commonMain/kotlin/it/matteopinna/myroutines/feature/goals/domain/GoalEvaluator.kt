package it.matteopinna.myroutines.feature.goals.domain

import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.daysUntil
import kotlinx.datetime.plus

/** The highest level reached. */
enum class Reached {
    NONE,
    MINIMUM,
    TARGET,
    IDEAL,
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
) {
    val goal: Goal get() = data.goal
    val fraction: Float get() = (value / levels.target).coerceIn(0.0, 1.0).toFloat()
}

/**
 * Turns linked activity, completed tasks and manual entries into progress, forecast and risk (spec §9).
 * Pure: the same data and day always give the same answer.
 */
object GoalEvaluator {
    const val TREND_DAYS = 31
    const val HISTORY_PERIODS = 6

    fun evaluate(data: GoalData, today: LocalDate): GoalStatus {
        when (data.goal.kind) {
            GoalKind.COMPOUND -> return evaluateCompound(data, today)
            GoalKind.OUTCOME -> return evaluateOutcome(data, today)
            else -> Unit
        }
        val goal = data.goal
        val window = goal.windowAt(today)
        val daily = dailyAmounts(data)
        val value = valueIn(data, daily, window, today)
        val reached = reachedLevel(goal.levels, value)
        val history =
            goal.previousWindows(today, HISTORY_PERIODS).map { previous ->
                val periodValue = valueIn(data, daily, previous, previous.end ?: today)
                PeriodResult(previous, periodValue, reachedLevel(goal.levels, periodValue))
            }
        val lastActive =
            daily
                .filterValues { it > 0 }
                .keys
                .filter { it <= today }
                .maxOrNull()
        val forecast =
            if (goal.state == GoalState.ACTIVE && goal.kind != GoalKind.CONSISTENCY) {
                forecast(goal, window, daily, value, today, history)
            } else {
                null
            }
        return GoalStatus(
            data = data,
            window = window,
            value = value,
            reached = reached,
            trend = trend(window, daily, today),
            forecast = forecast,
            risk = risk(data, window, value, forecast, history, lastActive, today),
            history = history,
            milestones = milestones(data, daily, value, today),
            lastActive = lastActive,
        )
    }

    fun reachedLevel(levels: Levels, value: Double): Reached =
        when {
            levels.ideal != null && value >= levels.ideal -> Reached.IDEAL
            value >= levels.target -> Reached.TARGET
            levels.minimum != null && levels.minimum > 0 && value >= levels.minimum -> Reached.MINIMUM
            else -> Reached.NONE
        }

    /** What each day adds, in the goal's measure. Completion counts percent points of the linked tasks. */
    private fun dailyAmounts(data: GoalData): Map<LocalDate, Double> {
        val result = mutableMapOf<LocalDate, Double>()

        fun add(day: LocalDate, amount: Double) {
            result[day] = (result[day] ?: 0.0) + amount
        }
        val facts = data.facts
        when (data.goal.kind) {
            GoalKind.TIME -> {
                facts.activity.forEach { add(it.day, it.minutes) }
            }

            GoalKind.FREQUENCY -> {
                (facts.activity.map { it.day } + facts.tasks.mapNotNull { it.completedOn }).toSet().forEach {
                    add(
                        it,
                        1.0,
                    )
                }
            }

            GoalKind.QUANTITY -> {
                facts.tasks.forEach { task -> task.completedOn?.let { add(it, 1.0) } }
            }

            GoalKind.COMPLETION -> {
                val total = facts.tasks.size
                if (total > 0) {
                    facts.tasks.forEach { task -> task.completedOn?.let { add(it, Goal.PERCENT / total) } }
                }
            }

            GoalKind.CONSISTENCY -> {
                // Like frequency: a day counts once, whatever happened in it.
                (facts.activity.map { it.day } + facts.tasks.mapNotNull { it.completedOn }).toSet().forEach {
                    add(it, 1.0)
                }
            }

            GoalKind.OUTCOME, GoalKind.COMPOUND -> {
                Unit
            }
        }
        data.entries.forEach { add(it.day, it.amount) }
        return result
    }

    private fun valueIn(data: GoalData, daily: Map<LocalDate, Double>, window: GoalWindow, upTo: LocalDate): Double {
        if (data.goal.kind == GoalKind.CONSISTENCY) return streak(daily, window.start, upTo).toDouble()
        if (data.goal.kind == GoalKind.COMPLETION) {
            // Tasks done before the goal started still count: completion is about the whole set.
            val tasks = data.facts.tasks
            val done = if (tasks.isEmpty()) 0.0 else Goal.PERCENT * tasks.count { it.completedOn != null } / tasks.size
            return (done + data.entries.sumOf { it.amount }).coerceIn(0.0, Goal.PERCENT)
        }
        return daily.entries
            .filter { it.key in window && it.key <= upTo }
            .sumOf { it.value }
            .coerceAtLeast(0.0)
    }

    internal fun trend(window: GoalWindow, daily: Map<LocalDate, Double>, today: LocalDate): List<DailyValue> {
        val last = minOf(today, window.end ?: today)
        val days = window.start.daysUntil(last) + 1
        if (days <= 0) return emptyList()
        val first = if (days > TREND_DAYS) last.plus(-(TREND_DAYS - 1), DateTimeUnit.DAY) else window.start
        return (0..first.daysUntil(last)).map { offset ->
            val day = first.plus(offset, DateTimeUnit.DAY)
            DailyValue(day, daily[day] ?: 0.0)
        }
    }

    /**
     * Days in a row with something done, ending on [upTo] or, if that day has nothing yet, on the day before:
     * a streak is not lost until the day is over.
     */
    private fun streak(daily: Map<LocalDate, Double>, from: LocalDate, upTo: LocalDate): Int {
        fun active(day: LocalDate) = day >= from && (daily[day] ?: 0.0) > 0
        var day = if (active(upTo)) upTo else upTo.plus(-1, DateTimeUnit.DAY)
        var count = 0
        while (active(day)) {
            count++
            day = day.plus(-1, DateTimeUnit.DAY)
        }
        return count
    }

    internal fun milestones(
        data: GoalData,
        daily: Map<LocalDate, Double>,
        value: Double,
        today: LocalDate,
    ): List<MilestoneStatus> {
        val goal = data.goal
        val automatic = goal.period == GoalPeriod.NONE
        val cumulative =
            daily.entries
                .filter { it.key >= goal.startDate && it.key <= today }
                .sortedBy { it.key }
                .runningFold(null as Pair<LocalDate, Double>?) { sum, entry ->
                    entry.key to ((sum?.second ?: 0.0) + entry.value)
                }.filterNotNull()
        return data.milestones.map { milestone ->
            val threshold = milestone.threshold?.takeIf { automatic }
            val reached = if (threshold != null) value >= threshold else milestone.reachedAt != null
            val reachedOn =
                when {
                    !reached -> null
                    threshold != null -> cumulative.firstOrNull { it.second >= threshold }?.first
                    else -> null
                }
            MilestoneStatus(
                milestone = milestone,
                reached = reached,
                reachedOn = reachedOn,
                overdue = !reached && milestone.dueDate != null && milestone.dueDate < today,
            )
        }
    }
}
