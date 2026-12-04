package it.matteopinna.myroutines.feature.goals.domain

import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.daysUntil
import kotlinx.datetime.plus
import kotlin.math.ceil
import kotlin.math.floor

private const val IDLE_DAYS = 7
private const val OPEN_ENDED_IDLE_DAYS = 14
private const val EARLY_DAYS = 3
private const val EARLY_SHARE = 0.2
private const val MEDIUM_DAYS = 7
private const val HIGH_DAYS = 14
private const val DEFAULT_MINIMUM_SHARE = 0.75
private const val MIN_HIT_RATE = 0.5
private const val MINUTES_STEP = 15.0

/** Forecast and risk of a goal with a pace (spec §9). Pure, like [GoalEvaluator] that calls them. */
internal fun forecast(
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

internal fun risk(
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
