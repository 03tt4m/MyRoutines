package it.matteopinna.myroutines.feature.goals.domain

import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.daysUntil
import kotlinx.datetime.plus
import kotlin.math.ceil
import kotlin.math.floor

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
    private const val IDLE_DAYS = 7
    private const val OPEN_ENDED_IDLE_DAYS = 14
    private const val EARLY_DAYS = 3
    private const val EARLY_SHARE = 0.2
    private const val MEDIUM_DAYS = 7
    private const val HIGH_DAYS = 14
    private const val DEFAULT_MINIMUM_SHARE = 0.75
    private const val MIN_HIT_RATE = 0.5
    private const val MINUTES_STEP = 15.0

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

    private fun trend(window: GoalWindow, daily: Map<LocalDate, Double>, today: LocalDate): List<DailyValue> {
        val last = minOf(today, window.end ?: today)
        val days = window.start.daysUntil(last) + 1
        if (days <= 0) return emptyList()
        val first = if (days > TREND_DAYS) last.plus(-(TREND_DAYS - 1), DateTimeUnit.DAY) else window.start
        return (0..first.daysUntil(last)).map { offset ->
            val day = first.plus(offset, DateTimeUnit.DAY)
            DailyValue(day, daily[day] ?: 0.0)
        }
    }

    private fun forecast(
        goal: Goal,
        window: GoalWindow,
        daily: Map<LocalDate, Double>,
        value: Double,
        today: LocalDate,
        history: List<PeriodResult>,
    ): Forecast? {
        if (today < window.start) return null
        val elapsed = window.elapsedDays(today)
        val periodGain = daily.entries.filter { it.key in window && it.key <= today }.sumOf { it.value }
        val pace = (periodGain / elapsed).coerceAtLeast(0.0)
        val left = window.daysLeftAfter(today)
        val target = goal.levels.target
        val missing = (target - value).coerceAtLeast(0.0)
        val activeDays = daily.count { it.key in window && it.key <= today && it.value > 0 }
        val confidence =
            when {
                history.size >= EARLY_DAYS -> if (elapsed >= MEDIUM_DAYS) Confidence.HIGH else Confidence.MEDIUM
                elapsed < MEDIUM_DAYS || activeDays < EARLY_DAYS -> Confidence.LOW
                elapsed < HIGH_DAYS || activeDays < MEDIUM_DAYS -> Confidence.MEDIUM
                else -> Confidence.HIGH
            }
        return Forecast(
            elapsedDays = elapsed,
            daysLeft = left,
            pacePerDay = pace,
            projected = left?.let { value + pace * it },
            neededPerDay = if (left == null || missing == 0.0) null else missing / (left + 1),
            expectedDate =
                if (missing == 0.0 || pace <= 0.0) {
                    null
                } else {
                    today.plus(ceil(missing / pace).toInt(), DateTimeUnit.DAY)
                },
            confidence = confidence,
        )
    }

    private fun risk(
        data: GoalData,
        window: GoalWindow,
        value: Double,
        forecast: Forecast?,
        history: List<PeriodResult>,
        lastActive: LocalDate?,
        today: LocalDate,
    ): Risk {
        val goal = data.goal
        if (goal.state != GoalState.ACTIVE) return Risk(RiskLevel.INACTIVE)
        val levels = goal.levels
        val hitRate = hitRate(history, levels)
        if (value >= levels.target) {
            val proposals = if (goal.period == GoalPeriod.NONE) listOf(Proposal.MarkCompleted) else emptyList()
            return Risk(RiskLevel.DONE, listOfNotNull(RiskReason.Reached, hitRate), proposals)
        }
        val fedByHand = goal.kind == GoalKind.QUANTITY || goal.kind == GoalKind.OUTCOME
        if (data.linkCount == 0 && data.entries.isEmpty() && !fedByHand) {
            return Risk(RiskLevel.NO_DATA, listOf(RiskReason.NothingLinked), listOf(Proposal.AddLinks))
        }
        if (today < window.start) return Risk(RiskLevel.TOO_EARLY)
        val idleDays = (lastActive ?: window.start).daysUntil(today)
        if (goal.kind == GoalKind.CONSISTENCY) {
            // The streak is alive while today or yesterday counts; after that it starts again from zero.
            val broken = value == 0.0 && lastActive != null
            return Risk(
                if (broken) RiskLevel.AT_RISK else RiskLevel.ON_TRACK,
                listOfNotNull(RiskReason.StreakBroken(idleDays).takeIf { broken }),
            )
        }
        val end = window.end
        if (end == null || forecast == null) {
            val idle = idleDays >= OPEN_ENDED_IDLE_DAYS
            return Risk(
                if (idle) RiskLevel.AT_RISK else RiskLevel.OPEN_ENDED,
                listOfNotNull(RiskReason.Idle(idleDays).takeIf { idle }),
            )
        }
        if (goal.period == GoalPeriod.NONE && today > end) {
            return Risk(
                RiskLevel.OFF_TRACK,
                listOf(RiskReason.Overdue(end)),
                listOfNotNull(
                    forecast.expectedDate?.let { Proposal.MoveDeadline(it) },
                    lowerTarget(goal, value),
                ),
            )
        }
        val projected = forecast.projected ?: value
        val length = window.length ?: 1
        val tooEarly = forecast.elapsedDays < EARLY_DAYS || forecast.elapsedDays < length * EARLY_SHARE
        // A one-day goal cannot be projected within the day: its history says more.
        if (goal.period == GoalPeriod.DAY) {
            val weak = hitRate != null && hitRate.hits < hitRate.periods * MIN_HIT_RATE
            return Risk(
                if (weak) RiskLevel.AT_RISK else RiskLevel.ON_TRACK,
                listOfNotNull(hitRate),
                listOfNotNull(lowerTarget(goal, averageOf(history)).takeIf { weak }),
            )
        }
        if (tooEarly) return Risk(RiskLevel.TOO_EARLY, listOfNotNull(hitRate))
        if (projected >= levels.target) {
            return Risk(RiskLevel.ON_TRACK, listOfNotNull(RiskReason.Projection(projected, levels.target), hitRate))
        }
        val threshold = levels.minimum ?: (levels.target * DEFAULT_MINIMUM_SHARE)
        val level = if (projected >= threshold) RiskLevel.AT_RISK else RiskLevel.OFF_TRACK
        val reasons =
            listOfNotNull(
                RiskReason.Projection(projected, levels.target),
                forecast.neededPerDay?.let { RiskReason.PaceGap(forecast.pacePerDay, it) },
                RiskReason.Idle(idleDays).takeIf { idleDays >= IDLE_DAYS },
                hitRate,
            )
        val proposals =
            listOfNotNull(
                forecast.neededPerDay?.let { Proposal.KeepPace(it) },
                lowerTarget(goal, projected),
                forecast.expectedDate
                    ?.takeIf { goal.period == GoalPeriod.NONE && goal.dueDate != null }
                    ?.let { Proposal.MoveDeadline(it) },
            )
        return Risk(level, reasons, proposals)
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

    /** Compound: how many subgoals reached their target (or were completed) against how many are required. */
    private fun evaluateCompound(data: GoalData, today: LocalDate): GoalStatus {
        val goal = data.goal
        val children = data.subgoals.map { evaluate(it, today) }
        val counted = children.filter { it.goal.state != GoalState.ABANDONED }
        val value = counted.count { it.reached >= Reached.TARGET || it.goal.state == GoalState.COMPLETED }.toDouble()
        val behind = counted.count { it.risk.level == RiskLevel.AT_RISK || it.risk.level == RiskLevel.OFF_TRACK }
        val risk =
            when {
                goal.state != GoalState.ACTIVE -> {
                    Risk(RiskLevel.INACTIVE)
                }

                value >= goal.levels.target -> {
                    Risk(RiskLevel.DONE, listOf(RiskReason.Reached), listOf(Proposal.MarkCompleted))
                }

                children.isEmpty() -> {
                    Risk(RiskLevel.NO_DATA, listOf(RiskReason.NoSubgoals))
                }

                behind > 0 -> {
                    Risk(RiskLevel.AT_RISK, listOf(RiskReason.SubgoalsBehind(behind)))
                }

                else -> {
                    Risk(RiskLevel.ON_TRACK)
                }
            }
        return GoalStatus(
            data = data,
            window = goal.windowAt(today),
            value = value,
            reached = reachedLevel(goal.levels, value),
            trend = emptyList(),
            forecast = null,
            risk = risk,
            history = emptyList(),
            milestones = milestones(data, emptyMap(), value, today),
            lastActive = null,
            subgoals = children,
        )
    }

    /**
     * Outcome: measurements taken by hand, from the start value towards the target, up or down. Progress is the
     * distance covered, so pace, forecast and risk work as for the other kinds; a step back counts as negative.
     */
    private fun evaluateOutcome(data: GoalData, today: LocalDate): GoalStatus {
        val goal = data.goal
        val start = goal.startValue ?: goal.levels.target
        val direction = if (goal.levels.target < start) -1.0 else 1.0
        val distance = kotlin.math.abs(goal.levels.target - start)
        val measurements = data.entries.filter { it.day <= today }.sortedBy { it.day }
        val daily = mutableMapOf<LocalDate, Double>()
        var previous = 0.0
        measurements.forEach { entry ->
            val progress = (entry.amount - start) * direction
            daily[entry.day] = (daily[entry.day] ?: 0.0) + progress - previous
            previous = progress
        }
        val value = previous.coerceAtLeast(0.0)
        // From here on the goal is measured in distance covered: 80 kg towards 75 kg is a target of 5.
        val levels = Levels(null, distance, null)
        val asDistance =
            data.copy(
                goal = goal.copy(levels = levels),
                milestones =
                    data.milestones.map { m ->
                        m.copy(threshold = m.threshold?.let { (it - start) * direction })
                    },
            )
        val window = goal.windowAt(today)
        val lastActive = measurements.lastOrNull()?.day
        val forecast =
            if (goal.state ==
                GoalState.ACTIVE
            ) {
                forecast(asDistance.goal, window, daily, value, today, emptyList())
            } else {
                null
            }
        val risk = risk(asDistance, window, value, forecast, emptyList(), lastActive, today)
        return GoalStatus(
            data = data,
            window = window,
            value = value,
            reached = reachedLevel(levels, value),
            trend = trend(window, daily, today),
            forecast = forecast,
            // A lower target would be a distance, not a value the user picked: only real changes are proposed.
            risk = risk.copy(proposals = risk.proposals.filter { it !is Proposal.LowerTarget }),
            history = emptyList(),
            milestones =
                milestones(asDistance, daily, value, today).map {
                    it.copy(
                        milestone =
                            data.milestones.first { m ->
                                m.id ==
                                    it.milestone.id
                            },
                    )
                },
            lastActive = lastActive,
            levels = levels,
            measured = measurements.lastOrNull()?.amount,
        )
    }

    private fun hitRate(history: List<PeriodResult>, levels: Levels): RiskReason.HitRate? {
        if (history.isEmpty()) return null
        val bar = levels.minimum?.takeIf { it > 0 } ?: levels.target
        return RiskReason.HitRate(history.count { it.value >= bar }, history.size)
    }

    private fun averageOf(history: List<PeriodResult>): Double =
        if (history.isEmpty()) 0.0 else history.sumOf { it.value } / history.size

    /** A lower target the current pace can reach, rounded down; null when it would not help. */
    private fun lowerTarget(goal: Goal, reachable: Double): Proposal.LowerTarget? {
        val step = if (goal.kind == GoalKind.TIME) MINUTES_STEP else 1.0
        val rounded = floor(reachable / step) * step
        return if (rounded > 0 && rounded < goal.levels.target) Proposal.LowerTarget(rounded) else null
    }

    private fun milestones(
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
