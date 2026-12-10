package it.matteopinna.myroutines.sync.calendar

import it.matteopinna.myroutines.core.calendar.CalendarLabel
import it.matteopinna.myroutines.core.calendar.CalendarLabelWriter
import it.matteopinna.myroutines.core.coroutines.AppDispatchers
import it.matteopinna.myroutines.core.error.AppError
import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import it.matteopinna.myroutines.sync.remote.CloudException
import kotlinx.coroutines.withContext

/** Saves the labels the user wrote in the settings (ADR 0047). */
internal class GoogleLabelWriter(
    private val database: MyRoutinesDatabase,
    private val api: GoogleCalendarApi,
    private val dispatchers: AppDispatchers,
) : CalendarLabelWriter {
    override suspend fun save(calendarId: String, labels: List<CalendarLabel>): Outcome<Unit> =
        withContext(dispatchers.io) {
            val calendar =
                database.googleCalendarQueries
                    .selectCalendars()
                    .executeAsList()
                    .firstOrNull { it.id == calendarId }
                    ?: return@withContext Outcome.Failure(AppError.NotFound("google_calendar", calendarId))
            try {
                GoogleLabelSync(database, api).save(calendar, labels)
                Outcome.Success(Unit)
            } catch (error: CloudException) {
                Outcome.Failure(AppError.Storage(error.message.orEmpty(), error))
            }
        }
}
