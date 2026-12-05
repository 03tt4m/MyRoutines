package it.matteopinna.myroutines.feature.calendar.domain

import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate

private const val MONTHS_PER_YEAR = 12

internal fun LocalDate.monthIndex(): Int = year * MONTHS_PER_YEAR + month.ordinal

internal fun dateOrNull(year: Int, month: Int, day: Int): LocalDate? =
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
