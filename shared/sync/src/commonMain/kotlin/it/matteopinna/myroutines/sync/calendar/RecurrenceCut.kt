package it.matteopinna.myroutines.sync.calendar

import it.matteopinna.myroutines.core.time.ZoneProvider
import kotlinx.datetime.LocalDate
import kotlinx.datetime.toLocalDateTime
import kotlinx.serialization.json.JsonObject
import kotlin.time.Instant

private const val RULE_DATE_LENGTH = 8
private const val UTC_RULE_DATE_TIME_LENGTH = 16

/** True when the event's recurrence ends (UNTIL) before [date], so the series was cut ahead of that day. */
internal fun JsonObject.wasCutBefore(date: LocalDate, segment: Segment, zones: ZoneProvider): Boolean {
    val rule = recurrenceLines().firstOrNull { it.startsWith("RRULE:") } ?: return false
    val until = rule.substringAfter("UNTIL=", "").substringBefore(';').takeIf { it.isNotBlank() } ?: return false
    val compact = until.substringBefore('T')
    val untilDate =
        if ('T' in until) {
            val zone =
                (this["start"] as? JsonObject)
                    ?.string("timeZone")
                    ?.let { runCatching { kotlinx.datetime.TimeZone.of(it) }.getOrNull() }
                    ?: zones.current()
            val instant = until.asUtcInstant() ?: return false
            instant.toLocalDateTime(zone).date
        } else {
            runCatching {
                LocalDate(
                    compact.substring(0, 4).toInt(),
                    compact.substring(4, 6).toInt(),
                    compact.substring(6, 8).toInt(),
                )
            }.getOrNull() ?: return false
        }
    return untilDate < date && (segment.until.isEmpty() || untilDate.toString() < segment.until)
}

private fun String.asUtcInstant(): Instant? {
    if (length != UTC_RULE_DATE_TIME_LENGTH || this[RULE_DATE_LENGTH] != 'T' || last() != 'Z') return null
    val iso = "${substring(
        0,
        4,
    )}-${substring(4, 6)}-${substring(6, 8)}T${substring(9, 11)}:${substring(11, 13)}:${substring(13, 15)}Z"
    return runCatching { Instant.parse(iso) }.getOrNull()
}
