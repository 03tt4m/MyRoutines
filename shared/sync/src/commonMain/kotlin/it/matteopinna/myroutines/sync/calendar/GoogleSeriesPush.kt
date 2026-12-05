package it.matteopinna.myroutines.sync.calendar

import it.matteopinna.myroutines.core.time.ZoneProvider
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import it.matteopinna.myroutines.database.SelectGooglePending
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.daysUntil
import kotlinx.datetime.plus
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Instant

/** Changes to a whole series: title, place, notes, rule and times are written on the series itself. */
internal class GoogleSeriesPush(
    private val database: MyRoutinesDatabase,
    private val api: GoogleCalendarApi,
    private val zones: ZoneProvider,
) {
    private val queries get() = database.googleCalendarQueries

    /**
     * Title, place, notes and (step 22f) times on the series itself, with its current etag: Google updates every
     * occurrence that has no change of its own. New times keep each occurrence on its day: the series starts on
     * the same date at the occurrence's new time of day, with its new length.
     */
    suspend fun patch(row: SelectGooglePending, seriesId: String, notify: Boolean): JsonObject? {
        val master = api.event(row.calendar_google_id, seriesId) ?: return null
        val startAndEnd = seriesStartAndEnd(row, master)
        val recurrence = seriesRecurrence(row, master, startAndEnd?.shiftDays ?: 0)
        val body =
            buildJsonObject {
                put("summary", row.title)
                put("description", row.notes)
                put("location", row.location)
                startAndEnd?.let {
                    put("start", it.start)
                    put("end", it.end)
                }
                recurrence?.let { put("recurrence", it) }
            }
        val patched = api.patch(row.calendar_google_id, seriesId, master.string("etag"), body, notify) ?: return null
        if (startAndEnd != null || recurrence != null) {
            // A changed start or rule gives occurrences new ids on Google; a full download replaces the cache.
            queries.resetSyncState(row.calendar_id)
            return patched
        }
        // The occurrence changed with its series: read it back for its new etag and link.
        return api.event(row.calendar_google_id, row.google_id ?: return null)
    }

    /**
     * Step 22g: the series' recurrence with the rule the user chose in place of its RRULE lines, keeping the days
     * taken out and added on Google. Null when there is no new rule or Google already has it.
     */
    private fun seriesRecurrence(row: SelectGooglePending, master: JsonObject, shiftDays: Int): JsonArray? {
        val lines = (master["recurrence"] as? JsonArray)?.mapNotNull { it.jsonPrimitive.contentOrNull } ?: return null
        val wanted = row.pending_rule?.takeIf { it.isNotBlank() }
        val wantedChanged = wanted != null && master.ruleLines() != wanted
        if (!wantedChanged && shiftDays == 0) return null
        val start = master["start"] as? JsonObject
        val zoneId = start?.string("timeZone") ?: row.time_zone
        val zone = zoneId?.let { runCatching { TimeZone.of(it) }.getOrNull() } ?: zones.current()
        val movedLines = lines.map { if (shiftDays == 0) it else it.shiftExceptionDates(shiftDays, zone) }
        val finalLines =
            if (wantedChanged) {
                movedLines.filterNot { it.isRule() } + wanted.lines()
            } else {
                movedLines
            }
        if (finalLines == lines) return null
        return JsonArray(finalLines.map(::JsonPrimitive))
    }

    /** Applies the selected occurrence's date, time and duration to the master start, shifting the whole series. */
    private suspend fun seriesStartAndEnd(row: SelectGooglePending, master: JsonObject): SeriesStartAndEnd? {
        val googleId = row.google_id ?: return null
        val current = api.event(row.calendar_google_id, googleId)?.toRemoteEvent() ?: return null
        val masterStart = master["start"] as? JsonObject ?: return null
        val masterEnd = master["end"] as? JsonObject ?: return null
        val zoneId = masterStart.string("timeZone") ?: row.time_zone
        val zone = zoneId?.let { runCatching { TimeZone.of(it) }.getOrNull() } ?: zones.current()
        return if (row.start_date != null) {
            allDayShift(row, current, masterStart, masterEnd)
        } else {
            timedShift(row, current, masterStart, masterEnd, zone)
        }
    }

    private fun allDayShift(
        row: SelectGooglePending,
        current: RemoteEvent,
        masterStart: JsonObject,
        masterEnd: JsonObject,
    ): SeriesStartAndEnd? {
        val rowStartDate = row.start_date ?: return null
        val currentDate = current.startDate?.let(LocalDate::parse) ?: return null
        val wantedDate = LocalDate.parse(rowStartDate)
        val shiftDays = currentDate.daysUntil(wantedDate)
        val first = masterStart.string("date")?.let(LocalDate::parse) ?: return null
        val last = masterEnd.string("date")?.let(LocalDate::parse) ?: return null
        if (shiftDays == 0) return null
        val start = buildJsonObject { put("date", first.plus(shiftDays, DateTimeUnit.DAY).toString()) }
        val end = buildJsonObject { put("date", last.plus(shiftDays, DateTimeUnit.DAY).toString()) }
        return SeriesStartAndEnd(start, end, shiftDays)
    }

    private fun timedShift(
        row: SelectGooglePending,
        current: RemoteEvent,
        masterStart: JsonObject,
        masterEnd: JsonObject,
        zone: TimeZone,
    ): SeriesStartAndEnd? {
        val currentStart = Instant.fromEpochMilliseconds(current.startAt).toLocalDateTime(zone)
        val wantedStart = Instant.fromEpochMilliseconds(row.start_at).toLocalDateTime(zone)
        val currentDuration = current.endAt - current.startAt
        val wantedDuration = row.end_at - row.start_at
        if (currentStart == wantedStart && currentDuration == wantedDuration) return null

        val firstStartAt = masterStart.string("dateTime")?.let(Instant::parse) ?: return null
        val firstEndAt = masterEnd.string("dateTime")?.let(Instant::parse) ?: return null
        val firstStart = firstStartAt.toLocalDateTime(zone)
        val shiftDays = currentStart.date.daysUntil(wantedStart.date)
        val start = LocalDateTime(firstStart.date.plus(shiftDays, DateTimeUnit.DAY), wantedStart.time).toInstant(zone)
        val end = start + wantedDuration.milliseconds

        fun moment(at: Instant) =
            buildJsonObject {
                put("dateTime", at.toString())
                put("timeZone", zone.id)
            }
        // If only the time/duration changed, preserve the master's date. Otherwise apply the occurrence's day shift.
        val movedStart = if (shiftDays == 0) LocalDateTime(firstStart.date, wantedStart.time).toInstant(zone) else start
        val masterDuration = firstEndAt.toEpochMilliseconds() - firstStartAt.toEpochMilliseconds()
        val movedEnd =
            movedStart +
                if (wantedDuration == currentDuration) masterDuration.milliseconds else wantedDuration.milliseconds
        return SeriesStartAndEnd(moment(movedStart), moment(movedEnd), shiftDays)
    }

    private data class SeriesStartAndEnd(
        val start: JsonObject,
        val end: JsonObject,
        val shiftDays: Int,
    )
}
