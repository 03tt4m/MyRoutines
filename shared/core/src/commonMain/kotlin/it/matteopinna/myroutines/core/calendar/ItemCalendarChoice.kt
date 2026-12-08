package it.matteopinna.myroutines.core.calendar

import kotlinx.coroutines.flow.Flow

/** A Google calendar the app can write to. */
data class CalendarOption(
    val id: String,
    val title: String,
)

/**
 * The calendar chosen for one event or task (ADR 0046): it wins over the category's calendar, which wins over
 * the default one. Implemented by `shared/sync`.
 */
interface ItemCalendarChoice {
    fun observeCalendars(): Flow<List<CalendarOption>>

    /** The calendar chosen for [itemId]; null when it follows category and default. */
    fun observeChoice(itemId: String): Flow<String?>

    suspend fun choose(itemId: String, calendarId: String?)
}
