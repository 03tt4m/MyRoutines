package it.matteopinna.myroutines.feature.goals.domain

import kotlinx.datetime.LocalDate
import kotlinx.datetime.daysUntil
import kotlin.math.floor

private const val IDLE_DAYS = 7
private const val OPEN_ENDED_IDLE_DAYS = 14
private const val EARLY_SHARE = 0.2
private const val DEFAULT_MINIMUM_SHARE = 0.75
private const val MIN_HIT_RATE = 0.5
private const val MINUTES_STEP = 15.0

/** Risk of a goal with its reasons and proposals (spec §9). Pure, like [GoalEvaluator] that calls it. */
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
    val hitRate = hitRate(history, goal.levels)
    if (value >= goal.levels.target) return reachedRisk(goal, hitRate)
    if (data.hasNothingFeedingIt()) {
        return Risk(RiskLevel.NO_DATA, listOf(RiskReason.NothingLinked), listOf(Proposal.AddLinks))
    }
    if (today < window.start) return Risk(RiskLevel.TOO_EARLY)
    val idleDays = (lastActive ?: window.start).daysUntil(today)
    val end = window.end
    return when {
        goal.kind == GoalKind.CONSISTENCY -> streakRisk(value, lastActive, idleDays)
        end == null || forecast == null -> openEndedRisk(idleDays)
        goal.period == GoalPeriod.NONE && today > end -> overdueRisk(goal, end, forecast, value)
        goal.period == GoalPeriod.DAY -> dailyRisk(goal, history, hitRate)
        isTooEarly(forecast, window) -> Risk(RiskLevel.TOO_EARLY, listOfNotNull(hitRate))
        else -> projectedRisk(goal, forecast, forecast.projected ?: value, hitRate, idleDays)
    }
}

private fun GoalData.hasNothingFeedingIt(): Boolean {
    val fedByHand = goal.kind == GoalKind.QUANTITY || goal.kind == GoalKind.OUTCOME
    return linkCount == 0 && entries.isEmpty() && !fedByHand
}

private fun reachedRisk(
    goal: Goal,
    hitRate: RiskReason.HitRate?,
): Risk {
    val proposals = if (goal.period == GoalPeriod.NONE) listOf(Proposal.MarkCompleted) else emptyList()
    return Risk(RiskLevel.DONE, listOfNotNull(RiskReason.Reached, hitRate), proposals)
}

/** The streak is alive while today or yesterday counts; after that it starts again from zero. */
private fun streakRisk(
    value: Double,
    lastActive: LocalDate?,
    idleDays: Int,
): Risk {
    val broken = value == 0.0 && lastActive != null
    return Risk(
        if (broken) RiskLevel.AT_RISK else RiskLevel.ON_TRACK,
        listOfNotNull(RiskReason.StreakBroken(idleDays).takeIf { broken }),
    )
}

private fun openEndedRisk(idleDays: Int): Risk {
    val idle = idleDays >= OPEN_ENDED_IDLE_DAYS
    return Risk(
        if (idle) RiskLevel.AT_RISK else RiskLevel.OPEN_ENDED,
        listOfNotNull(RiskReason.Idle(idleDays).takeIf { idle }),
    )
}

private fun overdueRisk(
    goal: Goal,
    end: LocalDate,
    forecast: Forecast,
    value: Double,
): Risk =
    Risk(
        RiskLevel.OFF_TRACK,
        listOf(RiskReason.Overdue(end)),
        listOfNotNull(
            forecast.expectedDate?.let { Proposal.MoveDeadline(it) },
            lowerTarget(goal, value),
        ),
    )

/** A one-day goal cannot be projected within the day: its history says more. */
private fun dailyRisk(
    goal: Goal,
    history: List<PeriodResult>,
    hitRate: RiskReason.HitRate?,
): Risk {
    val weak = hitRate != null && hitRate.hits < hitRate.periods * MIN_HIT_RATE
    return Risk(
        if (weak) RiskLevel.AT_RISK else RiskLevel.ON_TRACK,
        listOfNotNull(hitRate),
        listOfNotNull(lowerTarget(goal, averageOf(history)).takeIf { weak }),
    )
}

private fun isTooEarly(
    forecast: Forecast,
    window: GoalWindow,
): Boolean = forecast.elapsedDays < EARLY_DAYS || forecast.elapsedDays < (window.length ?: 1) * EARLY_SHARE

private fun projectedRisk(
    goal: Goal,
    forecast: Forecast,
    projected: Double,
    hitRate: RiskReason.HitRate?,
    idleDays: Int,
): Risk {
    val levels = goal.levels
    if (projected >= levels.target) {
        return Risk(RiskLevel.ON_TRACK, listOfNotNull(RiskReason.Projection(projected, levels.target), hitRate))
    }
    val threshold = levels.minimum ?: (levels.target * DEFAULT_MINIMUM_SHARE)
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
    return Risk(if (projected >= threshold) RiskLevel.AT_RISK else RiskLevel.OFF_TRACK, reasons, proposals)
}

private fun hitRate(
    history: List<PeriodResult>,
    levels: Levels,
): RiskReason.HitRate? {
    if (history.isEmpty()) return null
    val bar = levels.minimum?.takeIf { it > 0 } ?: levels.target
    return RiskReason.HitRate(history.count { it.value >= bar }, history.size)
}

private fun averageOf(history: List<PeriodResult>): Double =
    if (history.isEmpty()) 0.0 else history.sumOf { it.value } / history.size

/** A lower target the current pace can reach, rounded down; null when it would not help. */
private fun lowerTarget(
    goal: Goal,
    reachable: Double,
): Proposal.LowerTarget? {
    val step = if (goal.kind == GoalKind.TIME) MINUTES_STEP else 1.0
    val rounded = floor(reachable / step) * step
    return if (rounded > 0 && rounded < goal.levels.target) Proposal.LowerTarget(rounded) else null
}
