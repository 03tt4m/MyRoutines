package it.matteopinna.myroutines.feature.calendar.data

import it.matteopinna.myroutines.core.task.ForecastTask
import it.matteopinna.myroutines.feature.calendar.domain.CalendarItem
import it.matteopinna.myroutines.feature.calendar.domain.ItemRef
import it.matteopinna.myroutines.feature.calendar.domain.ItemType
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.atTime
import kotlinx.datetime.plus

private const val QUICK_MINUTES = 5
private const val NORMAL_MINUTES = 15
private const val MINUTES_PER_HOUR = 60

/** The time a fixed task takes: its duration, or the usual one of its size (ADR 0046). */
internal fun taskLength(duration: Int?, quick: Boolean): Int =
    duration?.takeIf { it > 0 } ?: if (quick) QUICK_MINUTES else NORMAL_MINUTES

internal fun CalendarItem.fixedAt(day: LocalDate, minute: Int, length: Int): CalendarItem {
    val end = minute + length
    return copy(
        start = day.atTime(minute / MINUTES_PER_HOUR, minute % MINUTES_PER_HOUR),
        end =
            day
                .plus(end / CalendarItem.MINUTES_PER_DAY, DateTimeUnit.DAY)
                .atTime(end % CalendarItem.MINUTES_PER_DAY / MINUTES_PER_HOUR, end % MINUTES_PER_HOUR),
        allDay = false,
    )
}

/** A coming repetition, drawn like the task it will be. */
internal fun ForecastTask.toItem(): CalendarItem {
    val item =
        CalendarItem(
            key = "forecast-$recurrenceId-$day",
            ref = ItemRef.TaskForecast(recurrenceId, day),
            type = if (planned) ItemType.PLANNED_TASK else ItemType.DEADLINE,
            title = title,
            start = day.atTime(0, 0),
            end = day.atTime(0, 0),
            allDay = true,
            recurring = true,
            hardDeadline = hardDeadline,
            color = color,
            overlapsFreely = planned && quick && !hasPlace,
        )
    return minute?.let { item.fixedAt(day, it, taskLength(durationMinutes, quick)) } ?: item
}
