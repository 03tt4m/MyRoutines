package it.matteopinna.myroutines.feature.calendar.domain

import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate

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
