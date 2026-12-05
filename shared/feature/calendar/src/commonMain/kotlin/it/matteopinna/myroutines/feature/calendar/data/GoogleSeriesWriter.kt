package it.matteopinna.myroutines.feature.calendar.data

import it.matteopinna.myroutines.database.MyRoutinesDatabase
import it.matteopinna.myroutines.database.SelectGoogleEvent
import it.matteopinna.myroutines.feature.calendar.domain.CalendarEvent
import it.matteopinna.myroutines.feature.calendar.domain.GoogleRule
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.daysUntil
import kotlinx.datetime.plus
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock
import kotlin.time.Instant

/** Step 22g: changes to a Google series, whole or from one occurrence on, shown at once on the cache (ADR 0008). */
internal class GoogleSeriesWriter(
    private val database: MyRoutinesDatabase,
    private val rules: GoogleSeriesRules,
    private val clock: Clock,
) {
    private val queries get() = database.googleCalendarQueries

    /**
     * Writes [event] on the series of the occurrence [id], inside the caller's transaction; with [following] only
     * on that occurrence and the later ones.
     */
    fun update(id: String, event: CalendarEvent, following: Boolean) {
        val row = queries.selectGoogleEvent(id).executeAsOneOrNull() ?: throw missingGoogleEvent(id)
        val series = row.recurring_id ?: throw missingGoogleEvent(id)
        val now = clock.now().toEpochMilliseconds()
        if (following) {
            queries.updateFollowingLocal(
                event.title,
                event.notes,
                event.location,
                id,
                now,
                row.calendar_id,
                series,
                row.start_at,
            )
        } else {
            queries.updateSeriesLocal(event.title, event.notes, event.location, id, now, row.calendar_id, series)
        }
        updateRule(row, event, following)
        val fields = event.toGoogleFields(row.time_zone ?: event.timeZone.id)
        val duration = fields.endAt - fields.startAt
        if (!moved(row, fields)) return
        queries.setSeriesOccurrenceFields(
            fields.startAt,
            fields.endAt,
            fields.startDate,
            fields.endDate,
            fields.timeZone,
            id,
        )
        val zone = rules.zone(row.time_zone)
        val shiftDays = shiftDays(row, fields, zone)
        val wantedTime =
            if (fields.startDate == null) {
                Instant.fromEpochMilliseconds(fields.startAt).toLocalDateTime(zone).time
            } else {
                null
            }
        val others =
            queries
                .selectSeriesOccurrences(row.calendar_id, series, id)
                .executeAsList()
                .filter { !following || it.start_at > row.start_at }
        others.forEach { occurrence ->
            val startDate = occurrence.start_date
            if (startDate != null) {
                shiftAllDay(occurrence.id, startDate, occurrence.end_date, shiftDays)
            } else {
                val oldStart = Instant.fromEpochMilliseconds(occurrence.start_at).toLocalDateTime(zone)
                val start =
                    LocalDateTime(oldStart.date.plus(shiftDays, DateTimeUnit.DAY), wantedTime ?: oldStart.time)
                        .toInstant(zone)
                        .toEpochMilliseconds()
                queries.setSeriesOccurrenceFields(
                    start,
                    start + duration,
                    null,
                    null,
                    occurrence.time_zone,
                    occurrence.id,
                )
            }
        }
    }

    private fun shiftDays(row: SelectGoogleEvent, fields: GoogleFields, zone: TimeZone): Int {
        val oldDate =
            row.start_date?.let(LocalDate::parse)
                ?: Instant.fromEpochMilliseconds(row.start_at).toLocalDateTime(zone).date
        val wantedDate =
            fields.startDate?.let(LocalDate::parse)
                ?: Instant.fromEpochMilliseconds(fields.startAt).toLocalDateTime(zone).date
        return oldDate.daysUntil(wantedDate)
    }

    private fun moved(row: SelectGoogleEvent, fields: GoogleFields): Boolean {
        val sameLength = fields.endAt - fields.startAt == row.end_at - row.start_at
        val sameDay = shiftDays(row, fields, rules.zone(row.time_zone)) == 0
        return !(sameDay && sameLength && fields.startAt == row.start_at)
    }

    private fun shiftAllDay(id: String, startDate: String, endDate: String?, shiftDays: Int) {
        val start = LocalDate.parse(startDate).plus(shiftDays, DateTimeUnit.DAY)
        val oldEnd = endDate?.let(LocalDate::parse) ?: LocalDate.parse(startDate).plus(1, DateTimeUnit.DAY)
        val end = oldEnd.plus(shiftDays, DateTimeUnit.DAY)
        queries.setSeriesOccurrenceFields(
            start.atStartOfDayIn(TimeZone.UTC).toEpochMilliseconds(),
            end.atStartOfDayIn(TimeZone.UTC).toEpochMilliseconds(),
            start.toString(),
            end.toString(),
            null,
            id,
        )
    }

    /**
     * Step 22g: a new rule for the series travels with this occurrence; for the whole series the other cached
     * occurrences show it at once, after a split the next download brings it. A rule the app cannot show stays as
     * Google has it.
     */
    private fun updateRule(row: SelectGoogleEvent, event: CalendarEvent, following: Boolean) {
        val series = row.recurring_id ?: return
        val stored =
            rules.read(series, row.pending_rule ?: row.series_rule, row.start_date, row.start_at, row.time_zone)
        if (stored == null || !event.recurrence.repeats || event.recurrence == stored) return
        val rule = GoogleRule.format(event.recurrence, allDay = row.start_date != null, rules.zone(row.time_zone))
        queries.setPendingRule(rule, row.id)
        if (!following) queries.showSeriesRuleLocal(rule, row.calendar_id, series)
    }
}
