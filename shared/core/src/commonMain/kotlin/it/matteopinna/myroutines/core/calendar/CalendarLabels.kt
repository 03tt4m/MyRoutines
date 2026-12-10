package it.matteopinna.myroutines.core.calendar

import it.matteopinna.myroutines.core.error.Outcome

/** A custom label of a Google calendar: a name and a colour (ARGB). A new one has an empty [id]. */
data class CalendarLabel(
    val id: String,
    val name: String,
    val color: Int,
) {
    companion object {
        /** Google's limits. */
        const val MAX_NAME = 50
        const val MAX_PER_CALENDAR = 200
    }
}

/** Writes labels to Google (ADR 0047). Implemented by `shared/sync`, used by `feature/calendar`. */
fun interface CalendarLabelWriter {
    /** Replaces the labels of the calendar with this local id. Needs the network. */
    suspend fun save(calendarId: String, labels: List<CalendarLabel>): Outcome<Unit>
}
