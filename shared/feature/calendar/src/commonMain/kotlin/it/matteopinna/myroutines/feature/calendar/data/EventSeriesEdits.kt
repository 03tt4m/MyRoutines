package it.matteopinna.myroutines.feature.calendar.data

import it.matteopinna.myroutines.core.time.ZoneProvider
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import it.matteopinna.myroutines.feature.calendar.domain.CalendarEvent
import it.matteopinna.myroutines.feature.calendar.domain.EditScope
import it.matteopinna.myroutines.feature.calendar.domain.Recurrence
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.daysUntil
import kotlinx.datetime.minus
import kotlinx.datetime.plus

/** Changes to one occurrence, the rest of a series or the whole of it. Runs inside the caller's transaction. */
internal class EventSeriesEdits(
    database: MyRoutinesDatabase,
    private val rows: EventRows,
    private val zones: ZoneProvider,
) {
    private val events = rows.events
    private val google = database.googleCalendarQueries

    fun save(seriesId: String, occurrence: LocalDate, edited: CalendarEvent, scope: EditScope, now: Long): String {
        val series = events.selectById(seriesId).executeAsOne().toDomain(zones)
        return when (effectiveScope(series, occurrence, scope)) {
            EditScope.ALL -> {
                moveAll(series, occurrence, edited, now)
            }

            EditScope.THIS -> {
                rows.put(series.copy(excludedDates = series.excludedDates + occurrence), now)
                rows.put(edited.copy(id = "", recurrence = Recurrence.NONE, excludedDates = emptySet()), now)
            }

            EditScope.FOLLOWING -> {
                rows.put(series.endingBefore(occurrence), now)
                val excluded = series.excludedDates.filterTo(mutableSetOf()) { it > occurrence }
                rows.put(edited.copy(id = "", excludedDates = excluded), now)
            }
        }
    }

    /** The editor shows the occurrence: the whole series moves by the same number of days. */
    private fun moveAll(series: CalendarEvent, occurrence: LocalDate, edited: CalendarEvent, now: Long): String {
        val shift = occurrence.daysUntil(edited.startDate)
        val start = series.startDate.plus(shift, DateTimeUnit.DAY)
        return rows.put(
            edited.copy(
                id = series.id,
                startDate = start,
                endDate = start.plus(edited.spanDays, DateTimeUnit.DAY),
                excludedDates = series.excludedDates.mapTo(mutableSetOf()) { it.plus(shift, DateTimeUnit.DAY) },
            ),
            now,
        )
    }

    fun delete(id: String, occurrence: LocalDate?, scope: EditScope, now: Long) {
        val series = events.selectById(id).executeAsOne().toDomain(zones)
        when (if (occurrence == null) EditScope.ALL else effectiveScope(series, occurrence, scope)) {
            EditScope.ALL -> {
                events.setDeleted(deletedAt = now, updatedAt = now, id = id)
                google.deleteGoogleEventImportByEvent(id)
                rows.record(id)
            }

            EditScope.THIS -> {
                rows.put(series.copy(excludedDates = series.excludedDates + requireNotNull(occurrence)), now)
            }

            EditScope.FOLLOWING -> {
                rows.put(series.endingBefore(requireNotNull(occurrence)), now)
            }
        }
    }

    /** A single event, or the first occurrence of a series, has no "this one only" or "from here on". */
    private fun effectiveScope(series: CalendarEvent, occurrence: LocalDate, scope: EditScope): EditScope =
        when {
            !series.recurrence.repeats -> EditScope.ALL
            scope == EditScope.FOLLOWING && occurrence <= series.startDate -> EditScope.ALL
            else -> scope
        }

    private fun CalendarEvent.endingBefore(occurrence: LocalDate): CalendarEvent =
        copy(
            recurrence = recurrence.copy(until = occurrence.minus(1, DateTimeUnit.DAY)),
            excludedDates = excludedDates.filterTo(mutableSetOf()) { it < occurrence },
        )
}
