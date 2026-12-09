package it.matteopinna.myroutines.feature.calendar.presentation.planner

import it.matteopinna.myroutines.feature.calendar.domain.CalendarItem
import kotlinx.datetime.LocalDate

private const val MINUTES_PER_DAY = 24 * 60
private const val SHORTEST_GAP = 15

/** One line of the day as a list: what is there, the kept-free times, the gaps and the present moment. */
internal sealed interface TimelineRow {
    val start: Int

    data class AllDay(
        val item: CalendarItem,
    ) : TimelineRow {
        override val start: Int = -1
    }

    data class Entry(
        val item: CalendarItem,
        override val start: Int,
        val end: Int,
    ) : TimelineRow

    data class Blocked(
        val range: IntRange,
        val name: String,
    ) : TimelineRow {
        override val start: Int = range.first
    }

    /** Free time between two things, open to be filled or kept free with "Blocca fascia". */
    data class Free(
        override val start: Int,
        val end: Int,
    ) : TimelineRow

    data class Now(
        override val start: Int,
    ) : TimelineRow
}

/**
 * The day in order. Free gaps are the stretches of [from]..[until] that neither an item nor a kept-free time
 * covers and that last at least a quarter of an hour. [nowMinute] is given for today only.
 */
internal fun timelineRows(
    day: LocalDate,
    items: List<CalendarItem>,
    blocked: List<IntRange>,
    names: Map<IntRange, String>,
    from: Int,
    until: Int,
    nowMinute: Int?,
): List<TimelineRow> {
    val allDay = items.filter { it.allDay }.map { TimelineRow.AllDay(it) }
    val timed =
        items.filterNot { it.allDay }.map { item ->
            val start = if (item.start.date < day) 0 else item.start.hour * 60 + item.start.minute
            val end = if (item.end.date > day) MINUTES_PER_DAY else item.end.hour * 60 + item.end.minute
            TimelineRow.Entry(item, start, maxOf(end, start))
        }
    val bands = blocked.map { TimelineRow.Blocked(it, names[it].orEmpty()) }
    val taken = (timed.map { it.start..it.end } + blocked).sortedBy { it.first }
    val gaps = mutableListOf<TimelineRow.Free>()
    var cursor = from
    for (range in taken) {
        if (range.first - cursor >= SHORTEST_GAP &&
            range.first <= until
        ) {
            gaps += TimelineRow.Free(cursor, minOf(range.first, until))
        }
        cursor = maxOf(cursor, range.last)
    }
    if (until - cursor >= SHORTEST_GAP) gaps += TimelineRow.Free(cursor, until)
    val now = nowMinute?.let { listOf(TimelineRow.Now(it)) }.orEmpty()
    return allDay +
        (timed + bands + gaps + now).sortedWith(compareBy<TimelineRow> { it.start }.thenBy { it is TimelineRow.Now })
}
