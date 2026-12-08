package it.matteopinna.myroutines.feature.tasks.data

import it.matteopinna.myroutines.feature.tasks.domain.RecurrenceRule
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.plus

/** How far a series made from a template goes: to [until], creating one week ahead at a time. */
internal class RepeatWindow(
    private val until: LocalDate?,
) {
    fun limit(rule: RecurrenceRule, start: LocalDate): RecurrenceRule {
        val week = start.plus(DAYS_AHEAD, DateTimeUnit.DAY)
        return rule.copy(until = until?.let { maxOf(it, start) } ?: week, horizonDays = DAYS_AHEAD)
    }

    private companion object {
        const val DAYS_AHEAD = 6
    }
}
