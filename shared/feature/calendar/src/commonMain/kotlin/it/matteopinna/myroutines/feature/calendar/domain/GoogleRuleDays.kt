package it.matteopinna.myroutines.feature.calendar.domain

import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.plus

internal fun isOrdinalWeekday(day: LocalDate, ordinal: Int): Boolean {
    val week = (day.day - 1) / 7 + 1
    if (ordinal > 0) return week == ordinal
    val first = LocalDate(day.year, day.month, 1)
    val nextMonth = first.plus(1, kotlinx.datetime.DateTimeUnit.MONTH)
    val weekdaysInMonth =
        generateSequence(first) { it.plus(1, kotlinx.datetime.DateTimeUnit.DAY) }
            .takeWhile { it < nextMonth }
            .filter { it.dayOfWeek == day.dayOfWeek }
            .toList()
    val expected = weekdaysInMonth.size + ordinal + 1
    return weekdaysInMonth.getOrNull(expected - 1) == day
}

internal fun isSetPositionDay(day: LocalDate, days: Set<DayOfWeek>, position: Int): Boolean {
    if (day.dayOfWeek !in days) return false
    val first = LocalDate(day.year, day.month, 1)
    val nextMonth = first.plus(1, kotlinx.datetime.DateTimeUnit.MONTH)
    val matches =
        generateSequence(first) { it.plus(1, kotlinx.datetime.DateTimeUnit.DAY) }
            .takeWhile { it < nextMonth }
            .filter { it.dayOfWeek in days }
            .toList()
    val index = if (position > 0) position - 1 else matches.lastIndex + position + 1
    return matches.getOrNull(index) == day
}
