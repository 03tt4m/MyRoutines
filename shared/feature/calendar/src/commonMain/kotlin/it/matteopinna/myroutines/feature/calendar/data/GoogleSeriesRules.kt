package it.matteopinna.myroutines.feature.calendar.data

import it.matteopinna.myroutines.core.time.ZoneProvider
import it.matteopinna.myroutines.feature.calendar.domain.GoogleRule
import it.matteopinna.myroutines.feature.calendar.domain.Recurrence
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Instant

/** The rules of Google series, read in the series' own zone. */
internal class GoogleSeriesRules(
    private val zones: ZoneProvider,
) {
    /** The rule of an occurrence's series, read on the occurrence's day in the series' zone. */
    fun read(
        recurringId: String?,
        rule: String?,
        startDate: String?,
        startAt: Long,
        zoneId: String?,
    ): Recurrence? {
        if (recurringId == null) return null
        val zone = zone(zoneId)
        val day = startDate?.let(LocalDate::parse) ?: Instant.fromEpochMilliseconds(startAt).toLocalDateTime(zone).date
        return GoogleRule.parse(rule, day, zone)
    }

    fun zone(id: String?): TimeZone =
        id?.let { runCatching { TimeZone.of(it) }.getOrNull() } ?: zones.current()
}
