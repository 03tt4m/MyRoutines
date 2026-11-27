package it.matteopinna.myroutines.feature.calendar.domain

import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.number
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime

/**
 * The repeat rule of a Google series (RFC 5545 RRULE, step 22g) as the editor shows it. Only what [Recurrence]
 * can say is read: a rule with a count, positions in the month, several rules or other parts stays as it is and
 * is changed from Google Calendar.
 */
object GoogleRule {
    /**
     * [rule] holds the series' RRULE lines; [occurrence] is the day of the occurrence being edited (a monthly or
     * yearly rule on a fixed day must fall on it) and [zone] the series' zone, for an UNTIL in UTC.
     */
    fun parse(rule: String?, occurrence: LocalDate, zone: TimeZone): Recurrence? {
        val line =
            rule
                ?.lines()
                ?.filter { it.isNotBlank() }
                ?.singleOrNull()
                ?.trim() ?: return null
        if (!line.startsWith(PREFIX, ignoreCase = true)) return null
        val parts =
            line
                .substring(PREFIX.length)
                .split(';')
                .filter { it.isNotBlank() }
                .map { it.split('=', limit = 2) }
        if (parts.any { it.size != 2 }) return null
        val values = parts.associate { (key, value) -> key.uppercase() to value.uppercase() }
        if (values.size != parts.size || values.keys.any { it !in KNOWN }) return null
        val frequency = FREQUENCIES[values["FREQ"]] ?: return null
        val interval = values["INTERVAL"]?.let { it.toIntOrNull() ?: return null } ?: 1
        if (interval !in 1..Recurrence.MAX_INTERVAL) return null
        val days = values["BYDAY"]?.let { parseDays(it) ?: return null }
        if (days != null && frequency != Frequency.WEEKLY) return null
        if (!fixedDayMatches(values, frequency, occurrence)) return null
        val until = values["UNTIL"]?.let { parseUntil(it, zone) ?: return null }
        return Recurrence(
            frequency = frequency,
            interval = interval,
            days = if (frequency == Frequency.WEEKLY) days ?: setOf(occurrence.dayOfWeek) else emptySet(),
            until = until,
        )
    }

    /** The RRULE line for [recurrence]. A timed series ends with the last second of its UNTIL day in [zone]. */
    fun format(recurrence: Recurrence, allDay: Boolean, zone: TimeZone): String =
        buildString {
            append(PREFIX).append("FREQ=").append(recurrence.frequency.name)
            if (recurrence.interval > 1) append(";INTERVAL=").append(recurrence.interval)
            if (recurrence.frequency == Frequency.WEEKLY && recurrence.days.isNotEmpty()) {
                append(";BYDAY=")
                append(recurrence.days.sortedBy { it.ordinal }.joinToString(",") { CODES.getValue(it) })
            }
            recurrence.until?.let { until ->
                append(";UNTIL=")
                if (allDay) {
                    append(until.compact())
                } else {
                    val utc = LocalDateTime(until, LAST_SECOND).toInstant(zone).toLocalDateTime(TimeZone.UTC)
                    append(utc.date.compact()).append('T').append(utc.time.compact()).append('Z')
                }
            }
        }

    private fun parseDays(value: String): Set<DayOfWeek>? {
        val days = value.split(',').map { code -> DAYS[code] ?: return null }
        return days.toSet().takeIf { it.isNotEmpty() }
    }

    /** A monthly or yearly rule on a fixed day is the same as one on the series' own day, if that is the day. */
    private fun fixedDayMatches(values: Map<String, String>, frequency: Frequency, occurrence: LocalDate): Boolean {
        val monthDay = values["BYMONTHDAY"]
        val month = values["BYMONTH"]
        return when {
            monthDay != null && frequency != Frequency.MONTHLY && frequency != Frequency.YEARLY -> false
            month != null && frequency != Frequency.YEARLY -> false
            monthDay != null && monthDay.toIntOrNull() != occurrence.day -> false
            else -> month == null || month.toIntOrNull() == occurrence.month.number
        }
    }

    private fun parseUntil(value: String, zone: TimeZone): LocalDate? {
        val day = value.take(DATE_LENGTH).toCompactDate() ?: return null
        val rest = value.drop(DATE_LENGTH)
        if (rest.isEmpty()) return day
        if (!rest.startsWith('T')) return null
        val time = rest.drop(1).take(TIME_LENGTH).toCompactTime() ?: return null
        return when (rest.drop(1 + TIME_LENGTH)) {
            "" -> day
            "Z" -> LocalDateTime(day, time).toInstant(TimeZone.UTC).toLocalDateTime(zone).date
            else -> null
        }
    }

    private fun String.toCompactDate(): LocalDate? {
        if (length != DATE_LENGTH || any { !it.isDigit() }) return null
        return runCatching {
            LocalDate(substring(0, 4).toInt(), substring(4, 6).toInt(), substring(6, 8).toInt())
        }.getOrNull()
    }

    private fun String.toCompactTime(): LocalTime? {
        if (length != TIME_LENGTH || any { !it.isDigit() }) return null
        return runCatching {
            LocalTime(substring(0, 2).toInt(), substring(2, 4).toInt(), substring(4, 6).toInt())
        }.getOrNull()
    }

    private fun LocalDate.compact(): String = toString().replace("-", "")

    private fun LocalTime.compact(): String =
        listOf(hour, minute, second).joinToString("") { it.toString().padStart(2, '0') }

    private const val PREFIX = "RRULE:"
    private const val DATE_LENGTH = 8
    private const val TIME_LENGTH = 6
    private val LAST_SECOND = LocalTime(23, 59, 59)
    private val KNOWN = setOf("FREQ", "INTERVAL", "BYDAY", "UNTIL", "BYMONTHDAY", "BYMONTH", "WKST")
    private val FREQUENCIES =
        mapOf(
            "DAILY" to Frequency.DAILY,
            "WEEKLY" to Frequency.WEEKLY,
            "MONTHLY" to Frequency.MONTHLY,
            "YEARLY" to Frequency.YEARLY,
        )
    private val CODES =
        mapOf(
            DayOfWeek.MONDAY to "MO",
            DayOfWeek.TUESDAY to "TU",
            DayOfWeek.WEDNESDAY to "WE",
            DayOfWeek.THURSDAY to "TH",
            DayOfWeek.FRIDAY to "FR",
            DayOfWeek.SATURDAY to "SA",
            DayOfWeek.SUNDAY to "SU",
        )
    private val DAYS = CODES.entries.associate { (day, code) -> code to day }
}
