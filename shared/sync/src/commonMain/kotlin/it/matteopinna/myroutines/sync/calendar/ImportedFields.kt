package it.matteopinna.myroutines.sync.calendar

import it.matteopinna.myroutines.core.time.ZoneProvider
import it.matteopinna.myroutines.core.time.minuteOfDay
import it.matteopinna.myroutines.database.Calendar_event
import it.matteopinna.myroutines.database.Google_event_import
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Instant

/** The fields of an event that an import compares and copies. */
internal data class ImportedFields(
    val title: String,
    val notes: String,
    val location: String,
    val startDate: String,
    val startMinute: Long?,
    val endDate: String,
    val endMinute: Long?,
    val timeZone: String,
)

internal fun GoogleImportedOccurrence.localFields(
    timeZoneId: String,
    fallbackTitle: String,
    zones: ZoneProvider,
): ImportedFields {
    val zone = runCatching { TimeZone.of(timeZoneId) }.getOrElse { zones.current() }
    val startDateText = startDate
    if (startDateText != null) {
        val start = LocalDate.parse(startDateText)
        val exclusiveEnd = endDate?.let(LocalDate::parse) ?: start.plus(1, DateTimeUnit.DAY)
        return ImportedFields(
            title = title.ifBlank { fallbackTitle },
            notes = notes,
            location = location,
            startDate = start.toString(),
            startMinute = null,
            endDate = maxOf(start, exclusiveEnd.minus(1, DateTimeUnit.DAY)).toString(),
            endMinute = null,
            timeZone = timeZoneId,
        )
    }
    val start = Instant.fromEpochMilliseconds(startAt).toLocalDateTime(zone)
    val end = Instant.fromEpochMilliseconds(endAt).toLocalDateTime(zone)
    return ImportedFields(
        title = title.ifBlank { fallbackTitle },
        notes = notes,
        location = location,
        startDate = start.date.toString(),
        startMinute = start.time.minuteOfDay().toLong(),
        endDate = end.date.toString(),
        endMinute = end.time.minuteOfDay().toLong(),
        timeZone = timeZoneId,
    )
}

internal fun Google_event_import.sourceFields() =
    ImportedFields(
        source_title,
        source_notes,
        source_location,
        source_start_date,
        source_start_minute,
        source_end_date,
        source_end_minute,
        source_time_zone,
    )

internal fun Google_event_import.conflictFields(title: String) =
    ImportedFields(
        title,
        conflict_notes.orEmpty(),
        conflict_location.orEmpty(),
        conflict_start_date ?: source_start_date,
        conflict_start_minute,
        conflict_end_date ?: source_end_date,
        conflict_end_minute,
        conflict_time_zone ?: source_time_zone,
    )

internal fun Calendar_event.importFields() =
    ImportedFields(title, notes, location, start_date, start_minute, end_date, end_minute, time_zone)
