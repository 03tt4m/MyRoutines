package it.matteopinna.myroutines.feature.calendar.domain

import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime

private fun LocalDate.compact(): String = toString().replace("-", "")

private fun LocalTime.compact(): String =
    listOf(hour, minute, second).joinToString("") { it.toString().padStart(2, '0') }

private val LAST_SECOND = LocalTime(23, 59, 59)

/** The RRULE line for [recurrence]. A timed series ends with the last second of its UNTIL day in [zone]. */
internal fun formatGoogleRule(recurrence: Recurrence, allDay: Boolean, zone: TimeZone): String =
    buildString {
        append(GoogleRule.PREFIX).append("FREQ=").append(recurrence.frequency.name)
        if (recurrence.interval > 1) append(";INTERVAL=").append(recurrence.interval)
        if (recurrence.frequency == Frequency.WEEKLY && recurrence.days.isNotEmpty()) {
            append(";BYDAY=")
            append(recurrence.days.sortedBy { it.ordinal }.joinToString(",") { GoogleRule.CODES.getValue(it) })
        }
        if (recurrence.frequency == Frequency.MONTHLY && recurrence.weekdayOrdinal != null) {
            append(
                ";BYDAY=",
            ).append(recurrence.weekdayOrdinal).append(GoogleRule.CODES.getValue(recurrence.days.single()))
        } else if (recurrence.frequency == Frequency.MONTHLY && recurrence.bySetPosition != null) {
            append(";BYDAY=")
            append(recurrence.days.sortedBy { it.ordinal }.joinToString(",") { GoogleRule.CODES.getValue(it) })
            append(";BYSETPOS=").append(recurrence.bySetPosition)
        }
        recurrence.count?.let { append(";COUNT=").append(it) }
        recurrence.until?.takeIf { recurrence.count == null }?.let { until ->
            append(";UNTIL=")
            if (allDay) {
                append(until.compact())
            } else {
                val utc = LocalDateTime(until, LAST_SECOND).toInstant(zone).toLocalDateTime(TimeZone.UTC)
                append(utc.date.compact()).append('T').append(utc.time.compact()).append('Z')
            }
        }
    }
