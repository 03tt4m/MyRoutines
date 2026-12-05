package it.matteopinna.myroutines.sync.calendar

import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.plus
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonPrimitive
import kotlin.time.Duration.Companion.days

private const val COMPACT_DATE_LENGTH = 8

/** The RRULE lines of a Google series, one per line; empty for an event that does not repeat. */
internal fun JsonObject.ruleLines(): String =
    (this["recurrence"] as? JsonArray)
        ?.mapNotNull { it.jsonPrimitive.contentOrNull }
        ?.filter { it.isRule() }
        ?.joinToString("\n")
        .orEmpty()

internal fun String.isRule(): Boolean = startsWith("RRULE:", ignoreCase = true)

/** EXDATE/RDATE refer to calendar dates too; move them with the series while keeping time, TZID and duration. */
internal fun String.shiftExceptionDates(days: Int, zone: TimeZone): String {
    val separator = indexOf(':')
    if (separator < 0) return this
    val name = substring(0, separator).substringBefore(';').uppercase()
    if (name !in setOf("EXDATE", "RDATE")) return this
    val values =
        substring(separator + 1).split(',').joinToString(",") { value ->
            value.split('/').joinToString("/") { part -> part.shiftRecurrenceDate(days, zone) }
        }
    return substring(0, separator + 1) + values
}

private fun String.shiftRecurrenceDate(days: Int, zone: TimeZone): String {
    val compact = take(8)
    if (compact.length != COMPACT_DATE_LENGTH || compact.any { !it.isDigit() }) return this
    val date =
        runCatching {
            LocalDate(compact.substring(0, 4).toInt(), compact.substring(4, 6).toInt(), compact.substring(6, 8).toInt())
        }.getOrNull() ?: return this
    val suffix = drop(8)
    if (suffix.length == COMPACT_DATE_LENGTH && suffix.startsWith('T') && suffix.endsWith('Z')) {
        val time = suffix.substring(1, 7)
        val localTime =
            runCatching {
                LocalTime(time.substring(0, 2).toInt(), time.substring(2, 4).toInt(), time.substring(4, 6).toInt())
            }.getOrNull() ?: return this
        val local = LocalDateTime(date, localTime).toInstant(TimeZone.UTC).toLocalDateTime(zone)
        val moved = LocalDateTime(local.date.plus(days, DateTimeUnit.DAY), local.time).toInstant(zone)
        val utc = moved.toLocalDateTime(TimeZone.UTC)
        val movedTime =
            listOf(utc.time.hour, utc.time.minute, utc.time.second).joinToString("") {
                it.toString().padStart(2, '0')
            }
        return utc.date.toString().replace("-", "") + "T" + movedTime + "Z"
    }
    return date.plus(days, DateTimeUnit.DAY).toString().replace("-", "") + suffix
}
