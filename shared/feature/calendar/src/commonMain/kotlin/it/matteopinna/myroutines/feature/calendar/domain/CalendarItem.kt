package it.matteopinna.myroutines.feature.calendar.domain

import it.matteopinna.myroutines.core.project.ProjectCalendarEventReference
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atTime
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime

/** Groups the user can show or hide in the calendar. */
enum class CalendarLayer {
    EVENTS,
    BLOCKS,
    TASKS,
    ROUTINES,
    ACTIVITY,
}

/** Spec §8: events, blocks, deadlines, routines and actual activity stay distinct things. */
enum class ItemType(
    val layer: CalendarLayer,
) {
    EVENT(CalendarLayer.EVENTS),
    BUFFER(CalendarLayer.EVENTS),
    TRAVEL(CalendarLayer.EVENTS),
    BLOCK(CalendarLayer.BLOCKS),

    /** A time the Planner keeps free, such as lunch: shown and editable, never moved. */
    RESERVED(CalendarLayer.BLOCKS),
    DEADLINE(CalendarLayer.TASKS),
    PLANNED_TASK(CalendarLayer.TASKS),
    ROUTINE(CalendarLayer.ROUTINES),
    ACTIVITY(CalendarLayer.ACTIVITY),

    /** A Google Calendar event that takes time (spec §8: external commitment). */
    GOOGLE(CalendarLayer.EVENTS),

    /** A Google event marked free, or from a calendar kept out of the Planner: shown, never blocks time. */
    GOOGLE_FREE(CalendarLayer.EVENTS),
}

/** Commitments that take time away from a plan. Deadlines and actual activity do not. */
val PLAN_BUSY_TYPES =
    setOf(
        ItemType.EVENT,
        ItemType.BLOCK,
        ItemType.BUFFER,
        ItemType.TRAVEL,
        ItemType.ROUTINE,
        ItemType.GOOGLE,
        // Only the ones with a fixed time: the others are all day.
        ItemType.PLANNED_TASK,
    )

/** What a calendar item opens. */
sealed interface ItemRef {
    data class Event(
        val id: String,
        val occurrence: LocalDate,
    ) : ItemRef

    data class Task(
        val id: String,
    ) : ItemRef

    /** A repetition not created yet: it becomes a task of its own the first time it is touched. */
    data class TaskForecast(
        val recurrenceId: String,
        val day: LocalDate,
    ) : ItemRef

    data class Routine(
        val id: String,
    ) : ItemRef

    data class Activity(
        val id: String,
    ) : ItemRef

    /** A kept-free time of [day], by its minutes. */
    data class Reserved(
        val day: LocalDate,
        val startMinute: Int,
        val endMinute: Int,
    ) : ItemRef

    /** A cached Google Calendar event, by its local id. */
    data class Google(
        val id: String,
    ) : ItemRef
}

/**
 * One thing shown in the calendar, in the device's time zone. All-day items start and end at midnight
 * and [end] is the last day they cover; timed items end at [end].
 */
data class CalendarItem(
    val key: String,
    val ref: ItemRef,
    val type: ItemType,
    val title: String,
    val start: LocalDateTime,
    val end: LocalDateTime,
    val allDay: Boolean,
    val color: Int? = null,
    /** The colour of the Google calendar the event is in, shown as a thin bar beside the event's own colour. */
    val calendarColor: Int? = null,
    val done: Boolean = false,
    /** A past occurrence of a series that was skipped or missed: kept as history, not done, not movable. */
    val missed: Boolean = false,
    val recurring: Boolean = false,
    val hardDeadline: Boolean = false,
    val location: String = "",
    /** A Google event the app may move without asking: writable calendar, no guests, details visible. */
    val editable: Boolean = false,
    /** Stable reference for linking an event to a project; null for items that are not calendar events. */
    val projectReference: ProjectCalendarEventReference? = null,
    /** Whether the user takes part in this event (calendar events only). */
    val presence: Presence = Presence.PRESENT,
    /** A time the Planner suggests and the user has not confirmed. */
    val proposed: Boolean = false,
    /** The task a block is time for. */
    val taskId: String? = null,
    /** A quick task without a place: the user can put it over an event, which stays as it is. */
    val overlapsFreely: Boolean = false,
) {
    /** Whether a plan has to go around it: not all day, a commitment, and the user takes part. */
    val takesPlanTime: Boolean get() = !allDay && !missed && type in PLAN_BUSY_TYPES && presence != Presence.ABSENT

    fun touches(day: LocalDate): Boolean {
        if (allDay) return day in start.date..end.date
        val dayStart = day.atTime(0, 0)
        val nextStart = day.plus(1, DateTimeUnit.DAY).atTime(0, 0)
        return start < nextStart && (end > dayStart || start >= dayStart)
    }

    /** Minutes from midnight of [day] where the item starts and ends, clipped to that day. */
    fun minutesOn(day: LocalDate): IntRange {
        val first = if (start.date < day) 0 else start.hour * 60 + start.minute
        val last = if (end.date > day) MINUTES_PER_DAY else end.hour * 60 + end.minute
        return first..maxOf(first, last)
    }

    companion object {
        const val MINUTES_PER_DAY = 24 * 60
    }
}

/** The occurrences of this event that touch [from]..[to], placed in [zone]. */
fun CalendarEvent.toItems(from: LocalDate, to: LocalDate, zone: TimeZone): List<CalendarItem> {
    // The event's own days can differ by one from the device's when the zones differ.
    val starts = occurrenceStarts(from.minus(1, DateTimeUnit.DAY), to.plus(1, DateTimeUnit.DAY))
    val type =
        when (kind) {
            EventKind.EVENT -> ItemType.EVENT
            EventKind.BLOCK -> ItemType.BLOCK
            EventKind.BUFFER -> ItemType.BUFFER
            EventKind.TRAVEL -> ItemType.TRAVEL
        }
    return starts.mapNotNull { day ->
        val lastDay = day.plus(spanDays, DateTimeUnit.DAY)
        val startTime = startTime
        val endTime = endTime
        val (start, end) =
            if (startTime == null || endTime == null) {
                day.atTime(0, 0) to lastDay.atTime(0, 0)
            } else {
                LocalDateTime(day, startTime).toInstant(timeZone).toLocalDateTime(zone) to
                    LocalDateTime(lastDay, endTime).toInstant(timeZone).toLocalDateTime(zone)
            }
        if (start.date > to || end.date < from) return@mapNotNull null
        CalendarItem(
            key = "event-$id-$day",
            ref = ItemRef.Event(id, day),
            type = type,
            title = title,
            start = start,
            end = end,
            allDay = allDay,
            color = color,
            recurring = recurrence.repeats,
            location = location,
            projectReference = ProjectCalendarEventReference.internal(id),
            presence = this.presence,
            proposed = kind == EventKind.BLOCK && origin == EventOrigin.PLANNER,
            taskId = this@toItems.taskId,
        )
    }
}
