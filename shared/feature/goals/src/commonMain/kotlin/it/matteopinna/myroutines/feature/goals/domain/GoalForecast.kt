package it.matteopinna.myroutines.feature.goals.domain

import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.plus
import kotlin.math.ceil

internal const val EARLY_DAYS = 3
private const val MEDIUM_DAYS = 7
private const val HIGH_DAYS = 14

/** Forecast of a goal with a pace (spec §9). Pure, like [GoalEvaluator] that calls it. */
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
