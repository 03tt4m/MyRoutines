package it.matteopinna.myroutines.feature.calendar.domain.planner

import it.matteopinna.myroutines.core.time.minuteOfDay
import kotlinx.datetime.LocalTime

private const val DAY_END = 24 * 60

/** The hours of one day in which the Planner may put tasks. */
data class DayHours(
    val start: LocalTime,
    val end: LocalTime,
) {
    fun isValid(): Boolean = end > start

    fun encode(): String = "${start.minuteOfDay()},${end.minuteOfDay()}"

    companion object {
        fun decode(value: String?): DayHours? =
            minutePair(value)?.let { (start, end) -> DayHours(start.toTime(), end.toTime()).takeIf { it.isValid() } }
    }
}

/** When the user goes to bed and gets up: nothing is proposed in between. */
data class Rest(
    val bed: LocalTime,
    val wake: LocalTime,
) {
    /** The minutes of one day spent resting. Going to bed after midnight leaves one stretch in the morning. */
    fun ranges(): List<IntRange> {
        val from = bed.minuteOfDay()
        val to = wake.minuteOfDay()
        return when {
            from == to -> emptyList()
            from < to -> listOf(from..to)
            else -> listOf(0..to, from..DAY_END).filter { it.last > it.first }
        }
    }

    fun encode(): String = "${bed.minuteOfDay()},${wake.minuteOfDay()}"

    companion object {
        fun decode(value: String?): Rest? = minutePair(value)?.let { (bed, wake) -> Rest(bed.toTime(), wake.toTime()) }
    }
}

private fun minutePair(value: String?): Pair<Int, Int>? {
    val parts = value?.split(',')?.mapNotNull { it.toIntOrNull() } ?: return null
    val valid = parts.size == 2 && parts.all { it in 0 until DAY_END }
    return if (valid) parts[0] to parts[1] else null
}
