package it.matteopinna.myroutines.feature.calendar.domain

import it.matteopinna.myroutines.core.error.Outcome
import kotlinx.coroutines.flow.Flow
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone

/** A Google calendar the user lets the app write to. */
data class GoogleCalendarRef(
    val id: String,
    val title: String,
    val color: Int,
)

/**
 * A Google Calendar event as the editor shows it. The times live in [event] (title, days, times, zone,
 * place, notes), the same shape as an internal event, so the editor fields are shared.
 */
data class GoogleEvent(
    val id: String,
    val calendar: GoogleCalendarRef,
    val event: CalendarEvent,
    /** The calendar is writable from the app and Google lets this account change the event. */
    val editable: Boolean,
    /** Other people are invited: a change sends them an update, so the editor asks first (spec C6). */
    val guests: Int,
    /** One occurrence of a Google series: changes apply to this occurrence only. */
    val occurrence: Boolean,
    val link: String?,
    /** Details hidden by the calendar's privacy setting. */
    val masked: Boolean,
)

/**
 * The Google Calendar cache (ADR 0008). Changes are written locally at once and marked for Google; the
 * calendar sync sends them, so everything works offline.
 */
interface GoogleEventRepository {
    /** Events of the selected calendars that touch [from]..[to], placed in [zone]. */
    fun observeItems(from: LocalDate, to: LocalDate, zone: TimeZone): Flow<List<CalendarItem>>

    fun observe(id: String): Flow<GoogleEvent?>

    fun observeWritableCalendars(): Flow<List<GoogleCalendarRef>>

    /** Returns the new event's local id. */
    suspend fun create(calendarId: String, event: CalendarEvent): Outcome<String>

    /**
     * Saves the changes; with [calendarId] also moves the event to that calendar (not for an occurrence of a
     * series, which Google cannot move alone).
     */
    suspend fun update(id: String, event: CalendarEvent, calendarId: String? = null): Outcome<Unit>

    /** Title, place and notes of [id]'s whole series; times stay as they are (ADR 0008). */
    suspend fun updateSeries(id: String, event: CalendarEvent): Outcome<Unit>

    /** Hidden at once, deleted on Google at the next pass. [undoDelete] brings it back before that. */
    suspend fun delete(id: String): Outcome<Unit>

    suspend fun undoDelete(id: String): Outcome<Unit>
}
