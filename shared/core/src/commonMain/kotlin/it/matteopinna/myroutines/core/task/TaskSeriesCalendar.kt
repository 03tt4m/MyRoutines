package it.matteopinna.myroutines.core.task

import kotlinx.datetime.LocalDate

/** What a repeating task with a day, with or without a time of day, shows on a calendar. */
data class SeriesContent(
    val title: String,
    val notes: String,
    val minute: Int,
    val durationMinutes: Int?,
    val quick: Boolean,
    val placeId: String?,
    val projectId: String?,
    val categoryId: String?,
    /** A repeating task of a day only: a whole-day event, and [minute] means nothing. */
    val allDay: Boolean = false,
)

/**
 * From [start], a date of the rule, the series reads as [content]; null when it has no time of day. [taskId] is
 * the occurrence it was read from.
 */
data class SeriesStretch(
    val start: LocalDate,
    val taskId: String,
    val content: SeriesContent?,
)

/** An occurrence already created: [date] is the one the series gave it, [day] the one it has now. */
data class SeriesDate(
    val taskId: String,
    val date: LocalDate,
    val day: LocalDate?,
    val content: SeriesContent?,
    val removed: Boolean,
    /** False for a date the rule does not produce any more. */
    val onRule: Boolean,
    /** The occurrence was completed: its event on Calendar shows a tick before the title. */
    val done: Boolean = false,
)

data class CalendarSeries(
    val recurrenceId: String,
    /** RFC 5545 rule without its end. */
    val rule: String,
    val until: LocalDate?,
    /** From today on, in order of start; empty when nothing is left to come. */
    val stretches: List<SeriesStretch>,
    val occurrences: List<SeriesDate>,
)

/**
 * The repeating tasks that a single recurring calendar event can express: the ones that follow the calendar,
 * without a condition and on the planned day.
 */
fun interface TaskSeriesCalendar {
    fun series(today: LocalDate): List<CalendarSeries>

    companion object {
        val NONE = TaskSeriesCalendar { emptyList() }
    }
}
