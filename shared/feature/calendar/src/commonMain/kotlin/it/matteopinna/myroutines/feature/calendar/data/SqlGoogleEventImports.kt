package it.matteopinna.myroutines.feature.calendar.data

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToOneOrNull
import it.matteopinna.myroutines.core.coroutines.AppDispatchers
import it.matteopinna.myroutines.core.error.AppError
import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.core.id.IdGenerator
import it.matteopinna.myroutines.core.project.ProjectCalendarEventReference
import it.matteopinna.myroutines.core.project.ProjectCalendarSource
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import it.matteopinna.myroutines.database.write
import it.matteopinna.myroutines.feature.calendar.domain.CalendarEvent
import it.matteopinna.myroutines.feature.calendar.domain.EventOrigin
import it.matteopinna.myroutines.feature.calendar.domain.GoogleEventImportRepository
import it.matteopinna.myroutines.feature.calendar.domain.Recurrence
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlin.time.Clock

/** Independent copies of Google events, linked to their source so changes on Google can reach them. */
internal class SqlGoogleEventImports(
    private val database: MyRoutinesDatabase,
    private val rows: EventRows,
    private val ids: IdGenerator,
    private val clock: Clock,
    private val dispatchers: AppDispatchers,
) : GoogleEventImportRepository {
    private val events = rows.events
    private val google = database.googleCalendarQueries

    override fun observeTracked(reference: ProjectCalendarEventReference): Flow<Boolean> {
        val calendarId = reference.calendarId
        if (reference.source != ProjectCalendarSource.GOOGLE || calendarId.isNullOrBlank()) return flowOf(false)
        return google
            .selectGoogleEventImportBySource(calendarId, reference.eventId)
            .asFlow()
            .mapToOneOrNull(dispatchers.io)
            .map { imported ->
                imported?.let { link ->
                    val event = events.selectById(link.calendar_event_id).executeAsOneOrNull()
                    event != null && event.deleted_at == null
                } == true
            }
    }

    override suspend fun importAndTrack(
        event: CalendarEvent,
        reference: ProjectCalendarEventReference,
    ): Outcome<String> {
        event.validate()?.let { return Outcome.Failure(it) }
        val calendarId = reference.calendarId
        if (reference.source != ProjectCalendarSource.GOOGLE || calendarId.isNullOrBlank()) {
            return Outcome.Failure(
                AppError.Validation("source", "Not a Google event", AppError.Validation.Reason.INVALID),
            )
        }
        return database.write(dispatchers) {
            val existing = google.selectGoogleEventImportBySource(calendarId, reference.eventId).executeAsOneOrNull()
            if (existing != null) {
                val importedEvent = events.selectById(existing.calendar_event_id).executeAsOneOrNull()
                if (importedEvent != null && importedEvent.deleted_at == null) return@write existing.calendar_event_id
                google.deleteGoogleEventImport(existing.id)
            }
            val id =
                rows.put(
                    event.copy(
                        id = "",
                        recurrence = Recurrence.NONE,
                        excludedDates = emptySet(),
                        origin = EventOrigin.USER,
                    ),
                    now(),
                )
            link(id, calendarId, reference.eventId)
            id
        }
    }

    /** Remembers what the source looked like when the copy [id] was made. */
    private fun link(id: String, calendarId: String, sourceEventId: String) {
        val row = events.selectById(id).executeAsOne()
        val timestamp = now()
        google.insertGoogleEventImport(
            id = ids.newId(),
            calendar_event_id = id,
            google_calendar_id = calendarId,
            google_event_id = sourceEventId,
            source_title = row.title,
            source_notes = row.notes,
            source_location = row.location,
            source_start_date = row.start_date,
            source_start_minute = row.start_minute,
            source_end_date = row.end_date,
            source_end_minute = row.end_minute,
            source_time_zone = row.time_zone,
            created_at = timestamp,
            updated_at = timestamp,
        )
    }

    private fun now(): Long = clock.now().toEpochMilliseconds()
}
