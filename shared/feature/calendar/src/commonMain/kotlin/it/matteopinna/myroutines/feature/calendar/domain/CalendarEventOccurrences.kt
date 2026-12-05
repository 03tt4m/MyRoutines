package it.matteopinna.myroutines.feature.calendar.domain

import it.matteopinna.myroutines.core.time.DAYS_PER_WEEK
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.daysUntil
import kotlinx.datetime.minus
import kotlinx.datetime.plus

internal fun CalendarEvent.startsBetween(from: LocalDate, to: LocalDate): List<LocalDate> {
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

private fun CalendarEvent.candidates(first: LocalDate, last: LocalDate): Sequence<LocalDate> {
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
            weeklyStarts(first, last)
        }

        Frequency.MONTHLY -> {
            monthlyStarts(first, last)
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

private fun CalendarEvent.weeklyStarts(first: LocalDate, last: LocalDate): Sequence<LocalDate> {
    val step = recurrence.interval
    val firstMonday = startDate.minus(startDate.dayOfWeek.ordinal, DateTimeUnit.DAY)
    val skippedWeeks = firstMonday.daysUntil(first) / 7 / step * step
    val days = recurrence.days.sortedBy { it.ordinal }
    return generateSequence(firstMonday.plus(skippedWeeks * DAYS_PER_WEEK, DateTimeUnit.DAY)) {
        it.plus(step * DAYS_PER_WEEK, DateTimeUnit.DAY)
    }.takeWhile { it <= last }
        .flatMap { monday -> days.asSequence().map { monday.plus(it.ordinal, DateTimeUnit.DAY) } }
        .takeWhile { it <= last }
}

private fun CalendarEvent.monthlyStarts(first: LocalDate, last: LocalDate): Sequence<LocalDate> {
    val step = recurrence.interval
    val startIndex = startDate.monthIndex()
    val skipped = maxOf(0, first.monthIndex() - startIndex - 1) / step * step
    return generateSequence(startIndex + skipped) { it + step }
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

private fun ordinalWeekday(year: Int, month: Int, day: DayOfWeek, ordinal: Int): LocalDate? {
    val first = LocalDate(year, month, 1)
    val firstMatch = first.plus((day.ordinal - first.dayOfWeek.ordinal).mod(DAYS_PER_WEEK), DateTimeUnit.DAY)
    if (ordinal == -1) {
        val lastDay = first.plus(1, DateTimeUnit.MONTH).minus(1, DateTimeUnit.DAY)
        return lastDay.minus((lastDay.dayOfWeek.ordinal - day.ordinal).mod(DAYS_PER_WEEK), DateTimeUnit.DAY)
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
