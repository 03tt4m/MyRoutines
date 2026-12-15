package it.matteopinna.myroutines.feature.calendar.domain

import kotlinx.datetime.LocalTime

private const val MINUTES_PER_HOUR = 60
private const val MINUTES_PER_DAY = 24 * MINUTES_PER_HOUR

/** A following commitment pushed later by one that now runs over it. */
data class ChainStep(
    val before: CalendarEvent,
    val after: CalendarEvent,
)

/**
 * The commitments of the same day that a lengthened [lengthened] now overlaps, each pushed to start where the one
 * before ends, keeping its own length. The chain stops at the first one that is clear of the end, and at one that
 * would run past midnight. Repeating events, trips (they follow their commitment) and all-day events stay put.
 */
fun chainAfter(lengthened: CalendarEvent, others: List<CalendarEvent>): List<ChainStep> {
    val start = lengthened.startTime?.minutes() ?: return emptyList()
    val end = lengthened.endTime?.minutes() ?: return emptyList()
    if (lengthened.startDate != lengthened.endDate) return emptyList()
    val following =
        others
            .filter { it.id != lengthened.id && it.kind != EventKind.TRAVEL && !it.recurrence.repeats }
            .filter { it.startDate == lengthened.startDate && it.endDate == lengthened.startDate }
            .filter { (it.startTime?.minutes() ?: -1) >= start && it.endTime != null }
            .sortedBy { it.startTime }
    val steps = mutableListOf<ChainStep>()
    var cursor = end
    for (next in following) {
        val from = requireNotNull(next.startTime).minutes()
        val to = requireNotNull(next.endTime).minutes()
        if (from >= cursor) break
        val shift = cursor - from
        if (to + shift >= MINUTES_PER_DAY) break
        steps += ChainStep(next, next.movedBy(0, shift))
        cursor = to + shift
    }
    return steps
}

private fun LocalTime.minutes(): Int = hour * MINUTES_PER_HOUR + minute
