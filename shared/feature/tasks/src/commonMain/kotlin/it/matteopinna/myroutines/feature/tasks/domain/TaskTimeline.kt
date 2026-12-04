package it.matteopinna.myroutines.feature.tasks.domain

import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.daysUntil
import kotlinx.datetime.plus

/**
 * Days shown by the Timeline layout (spec §3 Views "Timeline"): [days] days from [start].
 * The window moves by whole windows, and "Oggi" brings it back to today.
 */
data class TimelineWindow(
    val start: LocalDate,
    val days: Int,
) {
    init {
        require(days > 0) { "A timeline shows at least one day" }
    }

    val end: LocalDate get() = start.plus(DatePeriod(days = days - 1))

    val dates: List<LocalDate> get() = List(days) { start.plus(DatePeriod(days = it)) }

    fun shifted(windows: Int): TimelineWindow = copy(start = start.plus(DatePeriod(days = days * windows)))

    fun contains(date: LocalDate): Boolean = date in start..end
}

/** The days a task covers: from the planned day to the due day; a single date is a one-day span. */
data class DateSpan(
    val start: LocalDate,
    val end: LocalDate,
)

/** Null for a task without dates. A planned day after the due day still spans the two, in order. */
fun Task.dateSpan(): DateSpan? {
    val planned = plannedDate
    val due = dueDate
    return when {
        planned != null && due != null -> DateSpan(minOf(planned, due), maxOf(planned, due))
        planned != null -> DateSpan(planned, planned)
        due != null -> DateSpan(due, due)
        else -> null
    }
}

/**
 * A task drawn on the timeline: columns [first]..[last] of the window (0-based, already clipped).
 * [startsBefore] and [endsAfter] say the span goes on outside the window; [overdue] when the due day is past.
 */
data class TimelineBar(
    val task: Task,
    val first: Int,
    val last: Int,
    val startsBefore: Boolean,
    val endsAfter: Boolean,
    val overdue: Boolean,
)

data class TimelineLane(
    val key: GroupKey,
    val bars: List<TimelineBar>,
)

/**
 * The timeline of some groups in [window]. Only open tasks with a date are drawn, each in the lane of its
 * group, ordered by first day, then last day, then the group's own order. Open tasks without a date
 * and those outside the window are only counted, so the user knows they exist.
 */
data class TaskTimeline(
    val window: TimelineWindow,
    val lanes: List<TimelineLane>,
    val undated: Int,
    val before: Int,
    val after: Int,
) {
    val isEmpty: Boolean get() = lanes.isEmpty()
}

fun buildTimeline(groups: List<TaskGroup>, window: TimelineWindow, today: LocalDate): TaskTimeline {
    var undated = 0
    var before = 0
    var after = 0
    val lanes =
        groups.mapNotNull { group ->
            val bars =
                group.tasks
                    .filter { it.state.isOpen }
                    .mapNotNull { task ->
                        val span = task.dateSpan()
                        when {
                            span == null -> {
                                undated++
                                null
                            }

                            span.end < window.start -> {
                                before++
                                null
                            }

                            span.start > window.end -> {
                                after++
                                null
                            }

                            else -> {
                                bar(task, span, window, today)
                            }
                        }
                    }.sortedWith(compareBy<TimelineBar> { it.first }.thenBy { it.last })
            bars.takeIf { it.isNotEmpty() }?.let { TimelineLane(group.key, it) }
        }
    return TaskTimeline(window, lanes, undated, before, after)
}

private fun bar(task: Task, span: DateSpan, window: TimelineWindow, today: LocalDate): TimelineBar {
    val first = window.start.daysUntil(span.start).coerceAtLeast(0)
    val last = window.start.daysUntil(span.end).coerceAtMost(window.days - 1)
    return TimelineBar(
        task = task,
        first = first,
        last = last,
        startsBefore = span.start < window.start,
        endsAfter = span.end > window.end,
        overdue = task.dueDate?.let { it < today } == true,
    )
}

/** Whether the bar of this task can be dragged: it has a date, is open and its deadline is not hard. */
fun Task.canShiftDates(): Boolean = state.isOpen && !hardDeadline && dateSpan() != null

/**
 * The fields after moving the planned and due days by [days] (negative goes back), keeping the span; null
 * when the task cannot be dragged or [days] is zero. A hard deadline never moves with the bar.
 */
fun Task.shiftedDates(days: Int): TaskDetails? {
    if (days == 0 || !canShiftDates()) return null
    return details().copy(
        plannedDate = plannedDate?.plus(DatePeriod(days = days)),
        dueDate = dueDate?.plus(DatePeriod(days = days)),
        // The start and the preferred day travel with the task, or a bar moved back would end before it starts.
        startDate = startDate?.plus(DatePeriod(days = days)),
        preferredDate = preferredDate?.plus(DatePeriod(days = days)),
    )
}

/** Whole days a bar dragged [distance] across days [dayWidth] wide moves; both in the same unit. */
fun daysDragged(distance: Float, dayWidth: Float): Int =
    if (dayWidth <=
        0f
    ) {
        0
    } else {
        kotlin.math.round(distance / dayWidth).toInt()
    }
