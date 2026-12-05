package it.matteopinna.myroutines.sync.calendar

import it.matteopinna.myroutines.core.time.ZoneProvider
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonPrimitive
import kotlin.time.Duration.Companion.days
import kotlin.time.Instant

/** How far after the cut deleted occurrences are looked for, so they stay deleted in the new series. */
internal val CANCELLED_HORIZON = 730.days

/**
 * Where a series is cut: [at] is the original start of the first occurrence of the new part. All-day series work
 * on dates, placed at UTC midnight with [zone] UTC.
 */
internal data class SeriesCut(
    val at: Instant,
    val seriesStart: Instant,
    val allDay: Boolean,
    val zone: TimeZone,
) {
    companion object {
        fun of(master: JsonObject, instance: JsonObject, zone: TimeZone): SeriesCut? {
            val allDay = (master["start"] as? JsonObject)?.string("date") != null
            val at = instance.momentAt("originalStartTime") ?: instance.momentAt("start") ?: return null
            val seriesStart = master.momentAt("start") ?: return null
            return SeriesCut(at, seriesStart, allDay, if (allDay) TimeZone.UTC else zone)
        }
    }
}

internal fun ZoneProvider.zoneOf(master: JsonObject, fallback: String?): TimeZone =
    ((master["start"] as? JsonObject)?.string("timeZone") ?: fallback)
        ?.let { runCatching { TimeZone.of(it) }.getOrNull() } ?: current()

/** The instant of a `start`, `end` or `originalStartTime` object. */
internal fun JsonObject.momentAt(name: String): Instant? {
    val value = this[name] as? JsonObject ?: return null
    value.string("dateTime")?.let { return runCatching { Instant.parse(it) }.getOrNull() }
    return value.string("date")?.let { runCatching { LocalDate.parse(it).atStartOfDayIn(TimeZone.UTC) }.getOrNull() }
}

internal fun JsonObject.recurrenceLines(): List<String> =
    (this["recurrence"] as? JsonArray)?.mapNotNull { it.jsonPrimitive.contentOrNull }.orEmpty()
