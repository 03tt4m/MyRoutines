package it.matteopinna.myroutines.feature.calendar.domain

import it.matteopinna.myroutines.core.error.AppError
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.daysUntil
import kotlinx.datetime.minus
import kotlinx.datetime.plus

/** What an internal event is for (spec §8): an appointment, time kept for a task, a margin, a trip. */
enum class EventKind {
    EVENT,
    BLOCK,
    BUFFER,
    TRAVEL,
    ;

    companion object {
        fun fromStorage(value: String): EventKind = entries.firstOrNull { it.name == value } ?: EVENT
    }
}

/** Who made the event: the Planner only replaces its own blocks. */
enum class EventOrigin {
    USER,
    PLANNER,
    ;

    companion object {
        fun fromStorage(value: String): EventOrigin = if (value == PLANNER.name) PLANNER else USER
    }
}

enum class Frequency {
    NONE,
    DAILY,
    WEEKLY,
    MONTHLY,
    YEARLY,
    ;

    companion object {
        fun fromStorage(value: String): Frequency = entries.firstOrNull { it.name == value } ?: NONE
    }
}

/**
 * How a series repeats. Monthly and yearly series keep the day of the start: a series on the 31st
 * skips the months without one, and one on 29 February appears only in leap years.
 */
data class Recurrence(
    val frequency: Frequency = Frequency.NONE,
    val interval: Int = 1,
    val days: Set<DayOfWeek> = emptySet(),
    val until: LocalDate? = null,
) {
    val repeats: Boolean get() = frequency != Frequency.NONE

    companion object {
        val NONE = Recurrence()
        const val MAX_INTERVAL = 99
    }
}

/**
 * An event of the internal calendar. Times are wall-clock in [timeZone], the zone where it was created,
 * so a series at 9:00 stays at 9:00 across daylight saving time. All-day events have no times and keep
 * their days in any zone.
 */
data class CalendarEvent(
    val id: String,
    val title: String,
    val startDate: LocalDate,
    val startTime: LocalTime? = null,
    val endDate: LocalDate = startDate,
    val endTime: LocalTime? = null,
    val kind: EventKind = EventKind.EVENT,
    val timeZone: TimeZone = TimeZone.currentSystemDefault(),
    val notes: String = "",
    val location: String = "",
    val color: Int = 0,
    val taskId: String? = null,
    val recurrence: Recurrence = Recurrence.NONE,
    val excludedDates: Set<LocalDate> = emptySet(),
    val origin: EventOrigin = EventOrigin.USER,
    /** A block reserved for this goal (step 9d): time logged from it counts for the goal. */
    val goalId: String? = null,
) {
    val allDay: Boolean get() = startTime == null

    /** Days between the start and the end of one occurrence. */
    val spanDays: Int get() = startDate.daysUntil(endDate)

    fun validate(): AppError.Validation? {
        val start = startTime
        val end = endTime
        return when {
            title.isBlank() -> {
                AppError.Validation("title", "Title is empty")
            }

            endDate < startDate -> {
                AppError.Validation("end", "Ends before it starts")
            }

            (start == null) != (end == null) -> {
                AppError.Validation("end", "Only one of the times is set")
            }

            start != null && end != null && endDate == startDate && end <= start -> {
                AppError.Validation("end", "Ends before it starts")
            }

            recurrence.interval !in 1..Recurrence.MAX_INTERVAL -> {
                AppError.Validation("interval", "Out of range")
            }

            recurrence.frequency == Frequency.WEEKLY && recurrence.days.isEmpty() -> {
                AppError.Validation("days", "No day of the week")
            }

            recurrence.until?.let { it < startDate } == true -> {
                AppError.Validation("until", "Ends before it starts")
            }

            else -> {
                null
            }
        }
    }

    /** Start days of the occurrences that touch any day from [from] to [to], in the event's own zone. */
    fun occurrenceStarts(from: LocalDate, to: LocalDate): List<LocalDate> {
        // An occurrence that starts up to spanDays before [from] still reaches it.
        val earliest = from.minus(spanDays, DateTimeUnit.DAY)
        if (!recurrence.repeats) return if (startDate in earliest..to) listOf(startDate) else emptyList()
        val last = recurrence.until?.let { minOf(it, to) } ?: to
        if (last < startDate) return emptyList()
        return candidates(maxOf(earliest, startDate), last)
            .filter { it >= startDate && it >= earliest && it !in excludedDates }
            .toList()
    }

    private fun candidates(first: LocalDate, last: LocalDate): Sequence<LocalDate> {
        val step = recurrence.interval
        return when (recurrence.frequency) {
            Frequency.NONE -> {
                sequenceOf(startDate)
            }

            Frequency.DAILY -> {
                val skipped = startDate.daysUntil(first) / step * step
                generateSequence(startDate.plus(skipped, DateTimeUnit.DAY)) { it.plus(step, DateTimeUnit.DAY) }
                    .takeWhile { it <= last }
            }

            Frequency.WEEKLY -> {
                val firstMonday = startDate.minus(startDate.dayOfWeek.ordinal, DateTimeUnit.DAY)
                val skippedWeeks = firstMonday.daysUntil(first) / 7 / step * step
                val days = recurrence.days.sortedBy { it.ordinal }
                generateSequence(firstMonday.plus(skippedWeeks * 7, DateTimeUnit.DAY)) {
                    it.plus(step * 7, DateTimeUnit.DAY)
                }.takeWhile { it <= last }
                    .flatMap { monday -> days.asSequence().map { monday.plus(it.ordinal, DateTimeUnit.DAY) } }
                    .takeWhile { it <= last }
            }

            Frequency.MONTHLY -> {
                val startIndex = startDate.monthIndex()
                val skipped = maxOf(0, first.monthIndex() - startIndex - 1) / step * step
                generateSequence(startIndex + skipped) { it + step }
                    .takeWhile { it <= last.monthIndex() }
                    .mapNotNull { index -> dateOrNull(index / 12, index % 12 + 1, startDate.day) }
                    .takeWhile { it <= last }
            }

            Frequency.YEARLY -> {
                val skipped = maxOf(0, first.year - startDate.year - 1) / step * step
                generateSequence(startDate.year + skipped) { it + step }
                    .takeWhile { it <= last.year }
                    .mapNotNull { year -> dateOrNull(year, startDate.month.ordinal + 1, startDate.day) }
                    .takeWhile { it <= last }
            }
        }
    }
}

private fun LocalDate.monthIndex(): Int = year * 12 + month.ordinal

private fun dateOrNull(year: Int, month: Int, day: Int): LocalDate? =
    try {
        LocalDate(year, month, day)
    } catch (_: IllegalArgumentException) {
        null
    }

/** Storage bitmask: Monday = 1 ... Sunday = 64. */
internal fun Set<DayOfWeek>.toBits(): Int = sumOf { 1 shl it.ordinal }

internal fun daysFromBits(bits: Int): Set<DayOfWeek> =
    DayOfWeek.entries.filterTo(mutableSetOf()) {
        bits and
            (1 shl it.ordinal) !=
            0
    }
