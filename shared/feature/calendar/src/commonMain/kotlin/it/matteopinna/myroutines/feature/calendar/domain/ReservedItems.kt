package it.matteopinna.myroutines.feature.calendar.domain

import it.matteopinna.myroutines.feature.calendar.domain.planner.ReservedTime
import kotlinx.datetime.LocalDate
import kotlinx.datetime.atTime

private const val MINUTES_PER_HOUR = 60
private const val END_OF_DAY = 24 * MINUTES_PER_HOUR
private const val LAST_HOUR = 23
private const val LAST_MINUTE = 59

/** The kept-free times of [day] as calendar items, so they show beside the events. */
fun List<ReservedTime>.toItems(day: LocalDate): List<CalendarItem> =
    map { reserved ->
        val first = reserved.range.first
        val last = reserved.range.last
        CalendarItem(
            key = "reserved-$day-$first",
            ref = ItemRef.Reserved(day, first, last),
            type = ItemType.RESERVED,
            title = reserved.name.ifBlank { reserved.location },
            start = day.atTime(first / MINUTES_PER_HOUR, first % MINUTES_PER_HOUR),
            end =
                if (last >= END_OF_DAY) {
                    day.atTime(LAST_HOUR, LAST_MINUTE)
                } else {
                    day.atTime(last / MINUTES_PER_HOUR, last % MINUTES_PER_HOUR)
                },
            allDay = false,
            location = reserved.location,
        )
    }
