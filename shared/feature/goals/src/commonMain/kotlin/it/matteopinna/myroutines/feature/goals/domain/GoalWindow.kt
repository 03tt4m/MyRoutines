package it.matteopinna.myroutines.feature.goals.domain

import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.daysUntil
import kotlinx.datetime.isoDayNumber
import kotlinx.datetime.minus
import kotlinx.datetime.plus

/** Days a goal's progress counts in, both ends included. [end] is null for goals without deadline. */
data class GoalWindow(
    val start: LocalDate,
    val end: LocalDate?,
) {
    operator fun contains(day: LocalDate): Boolean = day >= start && (end == null || day <= end)

    /** Days from the start to [day], both included. */
    fun elapsedDays(day: LocalDate): Int = (start.daysUntil(minOf(day, end ?: day)) + 1).coerceAtLeast(0)

    /** Days after [day] until the end; null without end. */
    fun daysLeftAfter(day: LocalDate): Int? = end?.let { day.daysUntil(it).coerceAtLeast(0) }

    val length: Int? get() = end?.let { start.daysUntil(it) + 1 }
}

/** The period containing [day], cut to the goal's own start and deadline. */
fun Goal.windowAt(day: LocalDate): GoalWindow {
    if (period == GoalPeriod.NONE) return GoalWindow(startDate, dueDate)
    val start = period.periodStart(day)
    val end = period.periodStart(day).plus(1, period.unit()).minus(1, DateTimeUnit.DAY)
    return GoalWindow(maxOf(start, startDate), dueDate?.let { minOf(end, it) } ?: end)
}

/** Up to [count] periods before the one containing [day], latest first, none before the goal started. */
fun Goal.previousWindows(day: LocalDate, count: Int): List<GoalWindow> {
    if (period == GoalPeriod.NONE) return emptyList()
    val result = mutableListOf<GoalWindow>()
    var cursor = period.periodStart(day)
    repeat(count) {
        cursor = cursor.minus(1, period.unit())
        val end = cursor.plus(1, period.unit()).minus(1, DateTimeUnit.DAY)
        if (end < startDate) return result
        result += GoalWindow(maxOf(cursor, startDate), end)
    }
    return result
}

private fun GoalPeriod.unit(): DateTimeUnit.DateBased =
    when (this) {
        GoalPeriod.NONE, GoalPeriod.DAY -> DateTimeUnit.DAY
        GoalPeriod.WEEK -> DateTimeUnit.WEEK
        GoalPeriod.MONTH -> DateTimeUnit.MONTH
        GoalPeriod.YEAR -> DateTimeUnit.YEAR
    }

private fun GoalPeriod.periodStart(day: LocalDate): LocalDate =
    when (this) {
        GoalPeriod.NONE, GoalPeriod.DAY -> day
        GoalPeriod.WEEK -> day.minus(day.dayOfWeek.isoDayNumber - 1, DateTimeUnit.DAY)
        GoalPeriod.MONTH -> LocalDate(day.year, day.month, 1)
        GoalPeriod.YEAR -> LocalDate(day.year, 1, 1)
    }
