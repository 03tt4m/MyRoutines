package it.matteopinna.myroutines.feature.calendar.domain

import it.matteopinna.myroutines.core.error.Outcome
import kotlinx.coroutines.flow.Flow
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone

/** Which part of a series a change applies to. */
enum class EditScope {
    THIS,
    FOLLOWING,
    ALL,
}

interface EventRepository {
    /** Events and series that may have an occurrence from [from] to [to]. */
    fun observeBetween(from: LocalDate, to: LocalDate): Flow<List<CalendarEvent>>

    fun observe(id: String): Flow<CalendarEvent?>

    /** Creates the event when its id is blank, otherwise replaces it. Returns the id. */
    suspend fun save(event: CalendarEvent): Outcome<String>

    /**
     * Applies [edited] to the occurrence of [seriesId] that starts on [occurrence]. THIS detaches it as a
     * single event, FOLLOWING splits the series, ALL changes the whole series. Returns the id now holding it.
     */
    suspend fun saveOccurrence(
        seriesId: String,
        occurrence: LocalDate,
        edited: CalendarEvent,
        scope: EditScope,
    ): Outcome<String>

    /** Without [occurrence] the whole event goes. Deleted events can come back with [restore]. */
    suspend fun delete(id: String, occurrence: LocalDate? = null, scope: EditScope = EditScope.ALL): Outcome<Unit>

    suspend fun restore(id: String): Outcome<Unit>
}

/** Everything else the calendar shows: tasks with dates, routines on their days, actual activity. */
interface CalendarFeed {
    fun observe(from: LocalDate, to: LocalDate, zone: TimeZone): Flow<List<CalendarItem>>
}

data class TaskTarget(
    val id: String,
    val title: String,
)

/** Open tasks a block can reserve time for. */
interface TaskTargets {
    fun observeOpen(): Flow<List<TaskTarget>>
}
