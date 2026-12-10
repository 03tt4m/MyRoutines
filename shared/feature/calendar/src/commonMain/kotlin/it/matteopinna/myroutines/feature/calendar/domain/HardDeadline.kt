package it.matteopinna.myroutines.feature.calendar.domain

import it.matteopinna.myroutines.core.time.MINUTES_PER_DAY
import kotlinx.datetime.LocalDate

/** A deadline that must not be passed: the work ends before it. Without a time it is the end of its day. */
data class HardDeadline(
    val date: LocalDate,
    val minute: Int? = null,
) {
    /** The minute of [day] work must end by; 0 once the deadline is gone, null while its day is still ahead. */
    fun limitOn(day: LocalDate): Int? =
        when {
            day < date -> null
            day > date -> 0
            else -> minute ?: MINUTES_PER_DAY
        }

    /** Whether work ending at [endMinute] of [day] ends after the deadline. */
    fun isPassedBy(day: LocalDate, endMinute: Int): Boolean = limitOn(day)?.let { endMinute > it } == true
}
