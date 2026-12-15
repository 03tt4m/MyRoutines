package it.matteopinna.myroutines.feature.tasks.domain

import kotlinx.datetime.LocalDateTime

private const val QUICK_MINUTES = 5
private const val NORMAL_MINUTES = 15
private const val MINUTES_PER_HOUR = 60

/**
 * The user scheduled it and the moment has gone by with the task still open (ADR 0046): an earlier day, or
 * today once the fixed time and the task's length are over. It is never moved on its own. An occurrence of a
 * series that skips what is missed stays fixed on its day: it is closed at the end of it, not rescheduled.
 */
fun Task.needsRescheduling(now: LocalDateTime): Boolean {
    val day = plannedDate ?: return false
    if (!state.isOpen || day > now.date) return false
    if (day < now.date) return true
    if (skipsWhenMissed) return false
    val start = plannedMinute ?: return false
    val length = expectedMinutes ?: if (size == TaskSize.QUICK) QUICK_MINUTES else NORMAL_MINUTES
    return start + length <= now.hour * MINUTES_PER_HOUR + now.minute
}
