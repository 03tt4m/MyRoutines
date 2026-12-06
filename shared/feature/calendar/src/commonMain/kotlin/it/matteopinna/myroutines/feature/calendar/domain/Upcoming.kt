package it.matteopinna.myroutines.feature.calendar.domain

import kotlinx.datetime.LocalDateTime

/**
 * What is still ahead at [now], soonest first, at most [limit]: events in progress count, done items do not.
 * An all-day item counts until its last day is over.
 */
fun upcomingItems(items: List<CalendarItem>, now: LocalDateTime, limit: Int): List<CalendarItem> =
    items
        .filter { !it.done && if (it.allDay) it.end.date >= now.date else it.end > now }
        .sortedWith(compareBy<CalendarItem> { it.start.date }.thenBy { !it.allDay }.thenBy { it.start })
        .take(limit)
