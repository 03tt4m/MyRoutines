package it.matteopinna.myroutines.feature.calendar.data

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import it.matteopinna.myroutines.core.calendar.CalendarLabel
import it.matteopinna.myroutines.core.coroutines.AppDispatchers
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** The labels of the Google calendars, from the cache the sync keeps (ADR 0047). */
internal class GoogleLabels(
    private val database: MyRoutinesDatabase,
    private val dispatchers: AppDispatchers,
) {
    /** By local calendar id, each in Google's order. */
    fun observe(): Flow<Map<String, List<CalendarLabel>>> =
        database.googleLabelQueries
            .selectAllLabels()
            .asFlow()
            .mapToList(dispatchers.io)
            .map { rows ->
                rows.groupBy({ it.calendar_id }) { CalendarLabel(it.label_id, it.name, it.color.toInt()) }
            }
}

/** [labelId] when [calendarId] has it, otherwise no label. */
internal fun MyRoutinesDatabase.labelIn(calendarId: String, labelId: String?): String? =
    labelId?.takeIf { id -> googleLabelQueries.selectOfCalendar(calendarId).executeAsList().any { it.label_id == id } }
