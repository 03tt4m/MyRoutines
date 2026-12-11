package it.matteopinna.myroutines.feature.calendar.domain

import it.matteopinna.myroutines.core.time.MINUTES_PER_HOUR
import it.matteopinna.myroutines.core.time.minuteOfDay
import it.matteopinna.myroutines.feature.calendar.domain.planner.DayPlanner
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.plus

private const val LAST_HOUR = 23
private const val LAST_MINUTE = 59

/**
 * How much a clash matters (spec §8 conflicts): SERIOUS when it takes real time from an appointment, a Google
 * event or a trip; LIGHT for blocks, buffers and routines, which can move, and for a short overlap.
 */
enum class ConflictSeverity {
    LIGHT,
    SERIOUS,
}

data class TimeConflict(
    val title: String,
    val type: ItemType,
    val severity: ConflictSeverity,
)

/** A free time of the same length on one day. */
data class TimeSlot(
    val start: LocalDateTime,
    val end: LocalDateTime,
)

/** Hours of a day the alternatives may use, as the Planner's availability gives them. */
data class DayWindow(
    val start: LocalTime,
    val end: LocalTime,
)

data class ConflictCheck(
    val conflicts: List<TimeConflict>,
    val alternatives: List<TimeSlot>,
) {
    val serious: Boolean get() = conflicts.any { it.severity == ConflictSeverity.SERIOUS }

    companion object {
        val NONE = ConflictCheck(emptyList(), emptyList())
    }
}

/**
 * Finds what a timed draft overlaps and, when it overlaps something, up to three free times of the same
 * length: the first one later that day, the closest one earlier that day, and the same time the next day
 * (or the first free time of that day). Only what takes time in a plan counts ([CalendarItem.takesPlanTime]),
 * and never a quick task without a place ([CalendarItem.overlapsFreely]).
 */
object TimeConflicts {
    /** An overlap this short is LIGHT whatever it touches. */
    const val SHORT_OVERLAP_MINUTES = 15
    private const val STEP_MINUTES = 5
    private val FIXED = setOf(ItemType.EVENT, ItemType.GOOGLE, ItemType.TRAVEL)

    /**
     * [items] are the other things in the calendar on the draft's day and the next one, already without the
     * draft itself; [window] gives the usable hours of a day. The draft's own hours are always usable.
     */
    fun check(
        start: LocalDateTime,
        end: LocalDateTime,
        items: List<CalendarItem>,
        window: (LocalDate) -> DayWindow,
    ): ConflictCheck {
        if (end <= start) return ConflictCheck.NONE
        val busy = items.filter { it.takesPlanTime && !it.overlapsFreely }
        val conflicts =
            busy
                .filter { it.start < end && it.end > start }
                .map { TimeConflict(it.title, it.type, severity(it, start, end)) }
                .distinct()
                .sortedWith(compareByDescending<TimeConflict> { it.severity }.thenBy { it.title })
        if (conflicts.isEmpty()) return ConflictCheck.NONE
        if (start.date != end.date) return ConflictCheck(conflicts, emptyList())
        val day = start.date
        val from = start.time.minuteOfDay()
        val length = end.time.minuteOfDay() - from
        val today = free(day, busy, window(day), from, from + length)
        val nextDay = day.plus(1, DateTimeUnit.DAY)
        val tomorrow = free(nextDay, busy, window(nextDay), from, from + length)
        val alternatives =
            listOfNotNull(
                today.firstStart(length, notBefore = from)?.let { slot(day, it, length) },
                today.lastStart(length, endsBy = from)?.let { slot(day, it, length) },
                (tomorrow.startAt(from, length) ?: tomorrow.firstStart(length, notBefore = 0))
                    ?.let { slot(nextDay, it, length) },
            ).distinct()
        return ConflictCheck(conflicts, alternatives)
    }

    private fun severity(item: CalendarItem, start: LocalDateTime, end: LocalDateTime): ConflictSeverity {
        val overlap = minutesBetween(maxOf(item.start, start), minOf(item.end, end))
        return if (item.type in FIXED && overlap > SHORT_OVERLAP_MINUTES) {
            ConflictSeverity.SERIOUS
        } else {
            ConflictSeverity.LIGHT
        }
    }

    /** Free minutes of [day] in its window widened to the draft's own hours. */
    private fun free(
        day: LocalDate,
        busy: List<CalendarItem>,
        window: DayWindow,
        draftFrom: Int,
        draftTo: Int,
    ): List<IntRange> {
        val first = minOf(window.start.minuteOfDay(), draftFrom)
        val last = maxOf(window.end.minuteOfDay(), draftTo)
        return DayPlanner.freeSlots(first, last, busy.filter { it.touches(day) }.map { it.minutesOn(day) })
    }

    private fun List<IntRange>.firstStart(length: Int, notBefore: Int): Int? =
        firstNotNullOfOrNull { slot ->
            val begin = roundUp(maxOf(slot.first, notBefore))
            begin.takeIf { it + length <= slot.last }
        }

    private fun List<IntRange>.lastStart(length: Int, endsBy: Int): Int? =
        reversed().firstNotNullOfOrNull { slot ->
            val begin = roundDown(minOf(slot.last, endsBy) - length)
            begin.takeIf { it >= slot.first }
        }

    private fun List<IntRange>.startAt(start: Int, length: Int): Int? =
        start.takeIf { any { start >= it.first && start + length <= it.last } }

    private fun slot(day: LocalDate, start: Int, length: Int) =
        TimeSlot(LocalDateTime(day, start.toTime()), LocalDateTime(day, (start + length).toTime()))

    private fun roundUp(minute: Int): Int = (minute + STEP_MINUTES - 1) / STEP_MINUTES * STEP_MINUTES

    private fun roundDown(minute: Int): Int = minute / STEP_MINUTES * STEP_MINUTES

    /** Minutes past midnight; the end of the day (24:00) becomes 23:59, the last time a [LocalTime] holds. */
    private fun Int.toTime(): LocalTime =
        if (this >=
            CalendarItem.MINUTES_PER_DAY
        ) {
            LocalTime(LAST_HOUR, LAST_MINUTE)
        } else {
            LocalTime(
                this / MINUTES_PER_HOUR,
                this % MINUTES_PER_HOUR,
            )
        }

    private fun minutesBetween(from: LocalDateTime, to: LocalDateTime): Int {
        val days = (to.date.toEpochDays() - from.date.toEpochDays()).toInt()
        return days * CalendarItem.MINUTES_PER_DAY + to.time.minuteOfDay() - from.time.minuteOfDay()
    }
}
