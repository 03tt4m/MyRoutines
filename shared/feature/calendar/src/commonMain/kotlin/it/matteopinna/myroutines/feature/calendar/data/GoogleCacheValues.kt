package it.matteopinna.myroutines.feature.calendar.data

import it.matteopinna.myroutines.core.error.AppError
import it.matteopinna.myroutines.feature.calendar.domain.CalendarEvent
import it.matteopinna.myroutines.feature.calendar.domain.CalendarItem
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.atTime
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Instant

internal const val DAY_MS = 24 * 60 * 60 * 1000L
internal const val PENDING_CREATE = "CREATE"
internal const val PENDING_UPDATE = "UPDATE"
internal const val PENDING_DELETE = "DELETE"
internal const val PRIVACY_FULL = "FULL"
internal const val PRIVACY_BUSY = "BUSY"
internal val WRITER_ROLES = setOf("owner", "writer")

/** Device-local start and end; all-day events end on the last day they cover, as [CalendarItem] wants. */
internal fun googleSpan(
    startDate: String?,
    endDate: String?,
    startAt: Long,
    endAt: Long,
    zone: TimeZone,
): Pair<LocalDateTime, LocalDateTime> {
    if (startDate != null) {
        val first = LocalDate.parse(startDate)
        val exclusiveEnd = endDate?.let(LocalDate::parse) ?: first.plus(1, DateTimeUnit.DAY)
        val last = maxOf(first, exclusiveEnd.minus(1, DateTimeUnit.DAY))
        return first.atTime(0, 0) to last.atTime(0, 0)
    }
    return Instant.fromEpochMilliseconds(startAt).toLocalDateTime(zone) to
        Instant.fromEpochMilliseconds(endAt).toLocalDateTime(zone)
}

internal class GoogleFields(
    val startAt: Long,
    val endAt: Long,
    val startDate: String?,
    val endDate: String?,
    val timeZone: String?,
)

/** All-day: ISO dates with Google's exclusive end, instants at UTC midnight. Timed: instants. */
internal fun CalendarEvent.toGoogleFields(zoneId: String): GoogleFields {
    val start = startTime
    val end = endTime
    if (start == null || end == null) {
        val exclusiveEnd = endDate.plus(1, DateTimeUnit.DAY)
        return GoogleFields(
            startAt = startDate.atStartOfDayIn(TimeZone.UTC).toEpochMilliseconds(),
            endAt = exclusiveEnd.atStartOfDayIn(TimeZone.UTC).toEpochMilliseconds(),
            startDate = startDate.toString(),
            endDate = exclusiveEnd.toString(),
            timeZone = null,
        )
    }
    return GoogleFields(
        startAt = LocalDateTime(startDate, start).toInstant(timeZone).toEpochMilliseconds(),
        endAt = LocalDateTime(endDate, end).toInstant(timeZone).toEpochMilliseconds(),
        startDate = null,
        endDate = null,
        timeZone = zoneId,
    )
}

internal fun missingGoogleEvent(id: String) =
    IllegalStateException(AppError.NotFound("google_event", id).message)
