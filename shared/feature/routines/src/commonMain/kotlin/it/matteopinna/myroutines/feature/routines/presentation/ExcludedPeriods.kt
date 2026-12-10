package it.matteopinna.myroutines.feature.routines.presentation

import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus
import kotlinx.datetime.plus

private const val DAYS_IN_WEEK = 7

/** Excluded days that follow each other, shown and removed as one. */
internal fun excludedPeriods(days: Set<LocalDate>): List<List<LocalDate>> =
    days.sorted().fold(mutableListOf<MutableList<LocalDate>>()) { periods, day ->
        val last = periods.lastOrNull()
        if (last != null && last.last() == day.minus(DatePeriod(days = 1))) {
            last += day
        } else {
            periods += mutableListOf(day)
        }
        periods
    }

/** The month starting on [first] in weeks from Monday; null where a cell belongs to another month. */
internal fun monthCells(first: LocalDate): List<LocalDate?> {
    val days =
        generateSequence(first) { it.plus(DatePeriod(days = 1)) }.takeWhile { it.month == first.month }.toList()
    val cells = List<LocalDate?>(first.dayOfWeek.ordinal) { null } + days
    val trailing = (DAYS_IN_WEEK - cells.size % DAYS_IN_WEEK) % DAYS_IN_WEEK
    return cells + List(trailing) { null }
}
