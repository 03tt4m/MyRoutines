package it.matteopinna.myroutines.core.work

import kotlin.math.roundToInt

/**
 * How long a task is expected to take (ADR 0019): the fixed estimate wins; without it, the middle of the
 * range, or its only end when just one is set. Null when nothing was estimated.
 */
fun expectedMinutes(fixed: Int?, min: Int?, max: Int?): Int? =
    fixed ?: listOfNotNull(min, max).takeIf { it.isNotEmpty() }?.average()?.roundToInt()

/** The time already spent on a task and what the user wrote as left (ADR 0022). */
data class TimeLeft(
    /** Ledger time counted for the task. */
    val trackedMinutes: Int = 0,
    /** The time left as written by hand; null when never written. */
    val writtenMinutes: Int? = null,
    /** [trackedMinutes] when [writtenMinutes] was written: only later time is taken off it. */
    val writtenAtTracked: Int? = null,
) {
    /** Minutes still to spend; null when there is neither an estimate nor a written value. Never negative. */
    fun remaining(estimate: Int?): Int? {
        val written = writtenMinutes ?: return estimate?.let { (it - trackedMinutes).coerceAtLeast(0) }
        val spentSince = (trackedMinutes - (writtenAtTracked ?: trackedMinutes)).coerceAtLeast(0)
        return (written - spentSince).coerceAtLeast(0)
    }

    /** How long a plan should count for an open task: what is left, never less than a short block. */
    fun planned(estimate: Int?): Int? {
        val untouched = writtenMinutes == null && trackedMinutes == 0
        val left = remaining(estimate)
        return if (!untouched && left == 0) MIN_PLANNED_LEFT_MINUTES else left
    }
}

/** What an open task whose time ran out still gets in a plan. */
const val MIN_PLANNED_LEFT_MINUTES = 15
