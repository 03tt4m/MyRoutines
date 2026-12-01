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
 * How a series repeats. A fixed monthly or yearly day keeps the day of the start; a monthly rule may instead
 * select an ordinal weekday or a position from a set of weekdays.
 */
data class Recurrence(
    val frequency: Frequency = Frequency.NONE,
    val interval: Int = 1,
    val days: Set<DayOfWeek> = emptySet(),
    val until: LocalDate? = null,
    /** Finite series. The first occurrence counts as one. */
    val count: Int? = null,
    /** RFC 5545 ordinal for one monthly weekday, for example 2 = second Thursday, -1 = last Thursday. */
    val weekdayOrdinal: Int? = null,
    /** Selects a position from the monthly days in [days], for example -1 = last weekday. */
    val bySetPosition: Int? = null,
) {
    val repeats: Boolean get() = frequency != Frequency.NONE

    companion object {
        val NONE = Recurrence()
        const val MAX_INTERVAL = 99
        const val MAX_COUNT = 10_000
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
    /** Whether the user takes part in this event: PRESENT, ABSENT, or UNSURE. Default PRESENT. */
    val presence: Presence = Presence.PRESENT,
) {
    val allDay: Boolean get() = startTime == null

    /** Whether the event touches the user's time (PRESENT or UNSURE). */
    val countsAsAttending: Boolean get() = presence != Presence.ABSENT

    /** Days between the start and the end of one occurrence. */
    val spanDays: Int get() = startDate.daysUntil(endDate)

    fun validate(): AppError.Validation? {
        val start = startTime
        val end = endTime
        return when {
            title.isBlank() -> {
                AppError.Validation("title", "Title is empty", AppError.Validation.Reason.MISSING_TEXT)
            }

            endDate < startDate -> {
                AppError.Validation("end", "Ends before it starts", AppError.Validation.Reason.END_BEFORE_START)
            }

            (start == null) != (end == null) -> {
                AppError.Validation("end", "Only one of the times is set", AppError.Validation.Reason.INVALID)
            }

            start != null && end != null && endDate == startDate && end <= start -> {
                AppError.Validation("end", "Ends before it starts", AppError.Validation.Reason.END_BEFORE_START)
            }

            recurrence.interval !in 1..Recurrence.MAX_INTERVAL -> {
                AppError.Validation("interval", "Out of range", AppError.Validation.Reason.OUT_OF_RANGE)
            }

            recurrence.frequency == Frequency.WEEKLY && recurrence.days.isEmpty() -> {
                AppError.Validation("days", "No day of the week", AppError.Validation.Reason.INVALID)
            }

            recurrence.until?.let { it < startDate } == true -> {
                AppError.Validation("until", "Ends before it starts", AppError.Validation.Reason.END_BEFORE_START)
            }

            recurrence.count != null && recurrence.count !in 1..Recurrence.MAX_COUNT -> {
                AppError.Validation("count", "Out of range", AppError.Validation.Reason.OUT_OF_RANGE)
            }

            recurrence.count != null && recurrence.until != null -> {
                AppError.Validation(
                    "count",
                    "A series cannot have both a count and an end date",
                    AppError.Validation.Reason.INVALID,
                )
            }

            recurrence.weekdayOrdinal != null &&
                (
                    recurrence.frequency != Frequency.MONTHLY ||
                        recurrence.days.size != 1 ||
                        recurrence.weekdayOrdinal !in -5..5 ||
                        recurrence.weekdayOrdinal == 0
                ) -> {
                AppError.Validation("weekdayOrdinal", "Unsupported monthly weekday", AppError.Validation.Reason.INVALID)
            }

            recurrence.bySetPosition != null &&
                (
                    recurrence.frequency != Frequency.MONTHLY ||
                        recurrence.days.isEmpty() ||
                        recurrence.bySetPosition !in -5..5 ||
                        recurrence.bySetPosition == 0 ||
                        recurrence.weekdayOrdinal != null
                ) -> {
                AppError.Validation("bySetPosition", "Unsupported monthly position", AppError.Validation.Reason.INVALID)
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
        val occurrences =
            if (recurrence.count != null) {
                // COUNT is relative to DTSTART. Walk from the series start so month/week selectors do not
                // accidentally reset the limit when the visible calendar window moves forward.
                candidates(startDate, last).take(recurrence.count)
            } else {
                candidates(maxOf(earliest, startDate), last)
            }
        return occurrences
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
                    .mapNotNull { index ->
                        val year = index / 12
                        val month = index % 12 + 1
                        when {
                            recurrence.weekdayOrdinal != null -> {
                                ordinalWeekday(year, month, recurrence.days.single(), recurrence.weekdayOrdinal)
                            }

                            recurrence.bySetPosition != null -> {
                                positionedWeekday(year, month, recurrence.days, recurrence.bySetPosition)
                            }

                            else -> {
                                dateOrNull(year, month, startDate.day)
                            }
                        }
                    }.takeWhile { it <= last }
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

    private fun ordinalWeekday(year: Int, month: Int, day: DayOfWeek, ordinal: Int): LocalDate? {
        val first = LocalDate(year, month, 1)
        val firstMatch = first.plus((day.ordinal - first.dayOfWeek.ordinal).mod(7), DateTimeUnit.DAY)
        if (ordinal == -1) {
            val lastDay = first.plus(1, DateTimeUnit.MONTH).minus(1, DateTimeUnit.DAY)
            return lastDay.minus((lastDay.dayOfWeek.ordinal - day.ordinal).mod(7), DateTimeUnit.DAY)
        }
        val candidate = firstMatch.plus((ordinal - 1) * 7, DateTimeUnit.DAY)
        return candidate.takeIf { it.month == first.month }
    }

    private fun positionedWeekday(year: Int, month: Int, days: Set<DayOfWeek>, position: Int): LocalDate? {
        val first = LocalDate(year, month, 1)
        val nextMonth = first.plus(1, DateTimeUnit.MONTH)
        val matches =
            generateSequence(first) { it.plus(1, DateTimeUnit.DAY) }
                .takeWhile { it < nextMonth }
                .filter { it.dayOfWeek in days }
                .toList()
        val index = if (position > 0) position - 1 else matches.size + position
        return matches.getOrNull(index)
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

/** Whether the user takes part in an event. Default PRESENT. */
enum class Presence {
    /** The user will be there; the event blocks their time. */
    PRESENT,

    /** The user will not be there; the event does not block their time (shown dashed). */
    ABSENT,

    /** The user is not sure yet; the event tentatively blocks their time. */
    UNSURE,

    ;

    companion object {
        fun fromStorage(value: String): Presence = entries.firstOrNull { it.name == value } ?: PRESENT
    }
}
