package it.matteopinna.myroutines.sync.calendar

import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.number
import kotlinx.datetime.plus
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Instant

private const val DATE_LENGTH = 8
private const val DATE_TIME_LENGTH = 15

/** Dates and times written as one number: yyyyMMdd and HHmmss. */
private const val TWO_DIGITS = 100
private const val FOUR_DIGITS = 10_000
private const val YEAR_DIGITS = 4

/** How the new part of a split series moves: whole days, and a new time of day when it changed. */
internal data class SeriesMove(
    val days: Int,
    val time: LocalTime?,
)

/** EXDATE and RDATE lines. */
internal fun String.isDateList(): Boolean =
    substringBefore(':').substringBefore(';').uppercase() in setOf("EXDATE", "RDATE")

internal fun String.values(): List<String> = substringAfter(':').split(',').filter { it.isNotBlank() }

/** The zone named by the line's TZID, or [default]. */
internal fun String.zoneOr(default: TimeZone): TimeZone =
    substringBefore(':')
        .split(';')
        .firstOrNull { it.startsWith("TZID=", ignoreCase = true) }
        ?.substringAfter('=')
        ?.let { runCatching { TimeZone.of(it) }.getOrNull() } ?: default

/**
 * Every value of a date list through [change], which gets the value and its instant; null drops the value, and a
 * line left empty is null. Values that cannot be read stay as they are.
 */
internal fun String.mapValues(seriesZone: TimeZone, change: (RecurrenceDate, Instant) -> RecurrenceDate?): String? {
    val zone = zoneOr(seriesZone)
    val changed =
        values().mapNotNull { text ->
            val start = text.substringBefore('/')
            val at = start.recurrenceInstant(zone) ?: return@mapNotNull text
            val result = change(RecurrenceDate(start, zone), at) ?: return@mapNotNull null
            result.text + text.removePrefix(start)
        }
    return if (changed.isEmpty()) null else substringBefore(':') + ":" + changed.joinToString(",")
}

/** One value of a date list, as written, with the zone it is written in. */
internal data class RecurrenceDate(
    val text: String,
    val zone: TimeZone,
) {
    /** Moved in the series' own zone, written back in the value's form. */
    fun movedBy(move: SeriesMove, seriesZone: TimeZone): RecurrenceDate {
        val date = text.compactLocalDate() ?: return this
        if (text.length == DATE_LENGTH) {
            return copy(text = date.plus(move.days, DateTimeUnit.DAY).compact())
        }
        val local = text.recurrenceInstant(zone)?.toLocalDateTime(seriesZone) ?: return this
        val moved =
            LocalDateTime(local.date.plus(move.days, DateTimeUnit.DAY), move.time ?: local.time).toInstant(seriesZone)
        return copy(text = if (text.endsWith('Z')) moved.compactUtc() else moved.toLocalDateTime(zone).compact())
    }
}

/** `20261031`, `20261031T090000` (in [zone]) or `20261031T070000Z`. Null for anything else. */
internal fun String.recurrenceInstant(zone: TimeZone): Instant? {
    val date = compactLocalDate() ?: return null
    if (length == DATE_LENGTH) return date.atStartOfDayIn(zone)
    if (length < DATE_TIME_LENGTH || this[DATE_LENGTH] != 'T') return null
    val digits = substring(DATE_LENGTH + 1, DATE_TIME_LENGTH).toIntOrNull() ?: return null
    val time =
        runCatching {
            LocalTime(
                digits / FOUR_DIGITS,
                digits / TWO_DIGITS % TWO_DIGITS,
                digits % TWO_DIGITS,
            )
        }.getOrNull()
            ?: return null
    return LocalDateTime(date, time).toInstant(if (endsWith('Z')) TimeZone.UTC else zone)
}

internal fun Instant.compactUtc(): String = toLocalDateTime(TimeZone.UTC).compact() + "Z"

private fun String.compactLocalDate(): LocalDate? {
    val digits = take(DATE_LENGTH).takeIf { it.length == DATE_LENGTH }?.toIntOrNull() ?: return null
    return runCatching {
        LocalDate(digits / FOUR_DIGITS, digits / TWO_DIGITS % TWO_DIGITS, digits % TWO_DIGITS)
    }.getOrNull()
}

private fun LocalDate.compact(): String =
    year.toString().padStart(YEAR_DIGITS, '0') + two(month.number) + two(day)

private fun LocalDateTime.compact(): String = date.compact() + "T" + two(hour) + two(minute) + two(second)

private fun two(value: Int): String = value.toString().padStart(2, '0')
