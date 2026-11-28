package it.matteopinna.myroutines.feature.calendar.domain

import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.number
import kotlinx.datetime.plus
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime

/**
 * The repeat rule of a Google series (RFC 5545 RRULE, step 22g) as the editor shows it. The editor supports
 * COUNT, monthly ordinal weekdays and one monthly BYSETPOS. Unsupported combinations remain read only.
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
        val byDay = values["BYDAY"]?.let { parseDays(it) ?: return null }
        val days = byDay?.days
        val ordinal = byDay?.ordinal
        if (days != null && frequency != Frequency.WEEKLY && frequency != Frequency.MONTHLY) return null
        if (ordinal != null && (frequency != Frequency.MONTHLY || days?.size != 1)) return null
        val bySetPosition = values["BYSETPOS"]?.let { it.toIntOrNull() ?: return null }
        if (frequency == Frequency.MONTHLY && values["BYMONTHDAY"] != null && byDay != null) return null
        if (frequency == Frequency.MONTHLY && days != null && ordinal == null && bySetPosition == null) return null
        if (bySetPosition != null &&
            (
                frequency != Frequency.MONTHLY ||
                    days.isNullOrEmpty() ||
                    bySetPosition !in -5..5 ||
                    bySetPosition == 0 ||
                    ordinal != null
            )
        ) {
            return null
        }
        val count = values["COUNT"]?.let { it.toIntOrNull() ?: return null }
        if (count != null && (count !in 1..Recurrence.MAX_COUNT || values["UNTIL"] != null)) return null
        if (values["WKST"]?.let { it != "MO" } == true) return null
        if (!fixedDayMatches(values, frequency, occurrence)) return null
        if (ordinal != null &&
            (byDay?.days?.singleOrNull() != occurrence.dayOfWeek || !isOrdinalWeekday(occurrence, ordinal))
        ) {
            return null
        }
        if (bySetPosition != null && !isSetPositionDay(occurrence, days.orEmpty(), bySetPosition)) return null
        val until = values["UNTIL"]?.let { parseUntil(it, zone) ?: return null }
        return Recurrence(
            frequency = frequency,
            interval = interval,
            days =
                when (frequency) {
                    Frequency.WEEKLY -> days ?: setOf(occurrence.dayOfWeek)
                    Frequency.MONTHLY -> days.orEmpty()
                    else -> emptySet()
                },
            until = until,
            count = count,
            weekdayOrdinal = ordinal,
            bySetPosition = bySetPosition,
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
            if (recurrence.frequency == Frequency.MONTHLY && recurrence.weekdayOrdinal != null) {
                append(";BYDAY=").append(recurrence.weekdayOrdinal).append(CODES.getValue(recurrence.days.single()))
            } else if (recurrence.frequency == Frequency.MONTHLY && recurrence.bySetPosition != null) {
                append(";BYDAY=")
                append(recurrence.days.sortedBy { it.ordinal }.joinToString(",") { CODES.getValue(it) })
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

    private data class ByDay(
        val days: Set<DayOfWeek>,
        val ordinal: Int?,
    )

    private fun parseDays(value: String): ByDay? {
        val tokens = value.split(',')
        if (tokens.isEmpty()) return null
        val parsed =
            tokens.map { token ->
                val code = token.takeLast(2)
                val day = DAYS[code] ?: return null
                val ordinalText = token.dropLast(2)
                val ordinal = ordinalText.takeIf { it.isNotEmpty() }?.toIntOrNull()
                if (ordinalText.isNotEmpty() && (ordinal == null || ordinal !in -5..5 || ordinal == 0)) return null
                day to ordinal
            }
        if (parsed.map { it.second }.distinct().size > 1) return null
        val ordinal = parsed.first().second
        if (ordinal != null && parsed.size != 1) return null
        val days = parsed.map { it.first }.toSet().takeIf { it.isNotEmpty() } ?: return null
        return ByDay(days, ordinal)
    }

    private fun isOrdinalWeekday(day: LocalDate, ordinal: Int): Boolean {
        val week = (day.day - 1) / 7 + 1
        if (ordinal > 0) return week == ordinal
        val first = LocalDate(day.year, day.month, 1)
        val nextMonth = first.plus(1, kotlinx.datetime.DateTimeUnit.MONTH)
        val weekdaysInMonth =
            generateSequence(first) { it.plus(1, kotlinx.datetime.DateTimeUnit.DAY) }
                .takeWhile { it < nextMonth }
                .filter { it.dayOfWeek == day.dayOfWeek }
                .toList()
        val expected = weekdaysInMonth.size + ordinal + 1
        return weekdaysInMonth.getOrNull(expected - 1) == day
    }

    private fun isSetPositionDay(day: LocalDate, days: Set<DayOfWeek>, position: Int): Boolean {
        if (day.dayOfWeek !in days) return false
        val first = LocalDate(day.year, day.month, 1)
        val nextMonth = first.plus(1, kotlinx.datetime.DateTimeUnit.MONTH)
        val matches =
            generateSequence(first) { it.plus(1, kotlinx.datetime.DateTimeUnit.DAY) }
                .takeWhile { it < nextMonth }
                .filter { it.dayOfWeek in days }
                .toList()
        val index = if (position > 0) position - 1 else matches.lastIndex + position + 1
        return matches.getOrNull(index) == day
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
    private val KNOWN =
        setOf("FREQ", "INTERVAL", "BYDAY", "UNTIL", "COUNT", "BYSETPOS", "BYMONTHDAY", "BYMONTH", "WKST")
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
