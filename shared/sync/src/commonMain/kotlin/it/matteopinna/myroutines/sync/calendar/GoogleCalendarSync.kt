package it.matteopinna.myroutines.sync.calendar

import it.matteopinna.myroutines.core.id.IdGenerator
import it.matteopinna.myroutines.core.time.ZoneProvider
import it.matteopinna.myroutines.database.Google_calendar
import it.matteopinna.myroutines.database.Google_event
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import it.matteopinna.myroutines.database.SelectGooglePending
import it.matteopinna.myroutines.sync.remote.CloudException
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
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
import kotlin.time.Clock
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Instant

/** What one pass did, for the settings page. */
data class CalendarReport(
    val downloaded: Int,
    val uploaded: Int,
    val conflicts: Int,
    /** Copies of internal events written to or removed from Google (step 22e). */
    val copied: Int = 0,
    val copyRefused: Int = 0,
)

/** Why a local version was set aside (stored with it in google_event.conflict). */
enum class ConflictReason { EDITED_ON_GOOGLE, DELETED_ON_GOOGLE, REFUSED_BY_GOOGLE }

/**
 * One Google Calendar pass (ADR 0008): the account's calendar list, then local changes up, then each selected
 * calendar down, incrementally with its sync token. Google is the source of truth; a local change that loses
 * is kept in the event's conflict column for the user to apply again or discard.
 */
internal class GoogleCalendarSync(
    private val database: MyRoutinesDatabase,
    private val api: GoogleCalendarApi,
    private val ids: IdGenerator,
    private val clock: Clock,
    private val zones: ZoneProvider,
    private val copier: GoogleCopier? = null,
    private val importSync: GoogleEventImportSync,
) {
    private val queries get() = database.googleCalendarQueries

    suspend fun run(): CalendarReport {
        refreshCalendars()
        val (uploaded, conflicts) = push()
        val copies = copier?.run() ?: CopyReport()
        val downloaded =
            queries
                .selectCalendars()
                .executeAsList()
                .filter { it.selected == 1L }
                .sumOf { download(it) }
        return CalendarReport(downloaded, uploaded, conflicts, copies.copied + copies.removed, copies.refused)
    }

    /** The primary calendar's id is the account's address. */
    suspend fun accountEmail(): String? = api.calendars().firstOrNull { it.primary }?.googleId

    private suspend fun refreshCalendars() {
        val remote = api.calendars()
        val now = now()
        database.transaction {
            val local = queries.selectAllCalendars().executeAsList().associateBy { it.google_id }
            remote.forEach { calendar ->
                val existing = local[calendar.googleId]
                if (existing == null) {
                    queries.insertCalendar(
                        id = ids.newId(),
                        google_id = calendar.googleId,
                        title = calendar.title,
                        color = calendar.color.toLong(),
                        access_role = calendar.accessRole,
                        is_primary = calendar.primary.toLong(),
                        selected = (calendar.primary || calendar.shownInGoogle).toLong(),
                        // Spec v0.3 E2-E3: Google stays authoritative until the user enables writing.
                        writable = 0L,
                        created_at = now,
                        updated_at = now,
                    )
                } else {
                    queries.updateCalendarInfo(
                        title = calendar.title,
                        color = calendar.color.toLong(),
                        access_role = calendar.accessRole,
                        is_primary = calendar.primary.toLong(),
                        updated_at = now,
                        id = existing.id,
                    )
                }
            }
            val listed = remote.mapTo(mutableSetOf()) { it.googleId }
            local.values
                .filter { it.google_id !in listed && it.removed_at == null }
                .forEach {
                    queries.deleteGoogleEventImportsByCalendar(it.google_id)
                    queries.markCalendarRemoved(now, now, it.id)
                    queries.deleteCalendarEvents(it.id)
                    queries.resetSyncState(it.id)
                }
        }
    }

    private suspend fun push(): Pair<Int, Int> {
        var uploaded = 0
        var conflicts = 0
        queries
            .selectGooglePending()
            .executeAsList()
            .filter { it.writable == 1L && it.access_role in WRITER_ROLES }
            .forEach { row ->
                when (pushOne(row)) {
                    PushResult.DONE -> uploaded++
                    PushResult.CONFLICT -> conflicts++
                }
            }
        return uploaded to conflicts
    }

    private suspend fun pushOne(pendingRow: SelectGooglePending): PushResult {
        val notify = pendingRow.guests > 0
        val googleId = pendingRow.google_id
        var row = pendingRow
        when (row.pending) {
            PENDING_CREATE -> {
                val created = api.insert(row.calendar_google_id, row.fields().toGoogleBody(zones), notify)
                val event = created.toRemoteEvent()
                queries.markPushed(
                    event?.googleId ?: created.string("id"),
                    event?.etag,
                    event?.link,
                    row.updated_at,
                    row.id,
                )
                return PushResult.DONE
            }

            PENDING_DELETE -> {
                if (googleId != null) api.delete(row.calendar_google_id, googleId, notify)
                queries.deleteEvent(row.id)
                return PushResult.DONE
            }

            else -> {
                if (googleId == null) {
                    queries.setPending(PENDING_CREATE, row.updated_at, row.id)
                    return pushOne(row.copy(pending = PENDING_CREATE))
                }
                val source = row.source_calendar_google_id
                if (row.moved_from_calendar_id != null && source != null) {
                    val moved =
                        try {
                            api.move(source, googleId, row.calendar_google_id, notify)
                        } catch (error: CloudException.Server) {
                            if (error.status !in CLIENT_ERRORS) throw error
                            // Google will not move it (no permission on one of the calendars): it stays where it is.
                            queries.revertMove(row.id)
                            setAside(row, ConflictReason.REFUSED_BY_GOOGLE)
                            queries.setPending(null, row.updated_at, row.id)
                            row.moved_from_calendar_id?.let(queries::resetSyncState)
                            return PushResult.CONFLICT
                        }
                    if (moved == null) {
                        detach(row.id, row.fields(), row.pending)
                        return PushResult.CONFLICT
                    }
                    val etag = moved.toRemoteEvent()?.etag
                    queries.markMoved(etag, row.id)
                    row = row.copy(etag = etag, moved_from_calendar_id = null)
                }
                val series = row.recurring_id?.takeIf { row.series == 1L }
                return try {
                    val patched =
                        if (series != null) {
                            patchSeries(row, series, notify)
                        } else {
                            api.patch(
                                row.calendar_google_id,
                                googleId,
                                row.etag,
                                row.fields().toGoogleBody(zones),
                                notify,
                            )
                        }
                    if (patched == null) {
                        // Deleted on Google: the deletion wins, the local version is kept for the user.
                        detach(row.id, row.fields(), row.pending)
                        PushResult.CONFLICT
                    } else {
                        val event = patched.toRemoteEvent()
                        queries.markPushed(googleId, event?.etag, event?.link, row.updated_at, row.id)
                        PushResult.DONE
                    }
                } catch (_: EventChanged) {
                    val remote = api.event(row.calendar_google_id, googleId)?.toRemoteEvent()
                    if (remote == null || remote.cancelled) {
                        detach(row.id, row.fields(), row.pending)
                    } else {
                        setAside(row, ConflictReason.EDITED_ON_GOOGLE)
                        applyRemote(row.id, remote)
                    }
                    PushResult.CONFLICT
                } catch (error: CloudException.Server) {
                    if (error.status !in CLIENT_ERRORS) throw error
                    // Google will never accept this change (no permission, invalid data): keep it aside.
                    setAside(row, ConflictReason.REFUSED_BY_GOOGLE)
                    queries.setPending(null, row.updated_at, row.id)
                    queries.resetSyncState(row.calendar_id)
                    PushResult.CONFLICT
                }
            }
        }
    }

    /**
     * Title, place, notes and (step 22f) times on the series itself, with its current etag: Google updates every
     * occurrence that has no change of its own. New times keep each occurrence on its day: the series starts on
     * the same date at the occurrence's new time of day, with its new length.
     */
    private suspend fun patchSeries(row: SelectGooglePending, seriesId: String, notify: Boolean): JsonObject? {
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
        if (row.start_date != null) {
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

    /**
     * Downloads one calendar. Full when it has no token, the token expired, or the window needs to move
     * forward; incremental otherwise. Returns how many events changed.
     */
    private suspend fun download(calendar: Google_calendar): Int {
        val now = clock.now()
        val token = calendar.sync_token
        val windowEnd = calendar.window_end
        val fresh = token != null && windowEnd != null && windowEnd > (now + WINDOW_MARGIN).toEpochMilliseconds()
        if (fresh) {
            try {
                val page = api.events(calendar.google_id, token, null, null)
                return apply(calendar, page, full = false, windowEnd = windowEnd).also { fillSeriesRules(calendar) }
            } catch (_: SyncTokenExpired) {
                // Fall through to a full download.
            }
        }
        val to = now + WINDOW_AHEAD
        val page = api.events(calendar.google_id, null, now - WINDOW_BEHIND, to)
        return apply(
            calendar,
            page,
            full = true,
            windowEnd = to.toEpochMilliseconds(),
        ).also { fillSeriesRules(calendar) }
    }

    /**
     * Step 22g: the repeat rule of each series of a writable calendar that has none yet, read from the series
     * itself (the download lists occurrences only). One call per series, and only when its occurrences changed
     * or after a full download. A series Google no longer has, or one the account cannot read, gets an empty rule.
     */
    private suspend fun fillSeriesRules(calendar: Google_calendar) {
        queries.selectSeriesWithoutRule(calendar.id).executeAsList().forEach { seriesId ->
            val master =
                try {
                    api.event(calendar.google_id, seriesId)
                } catch (error: CloudException.Server) {
                    if (error.status !in CLIENT_ERRORS) throw error
                    null
                }
            queries.setSeriesRule(master?.ruleLines().orEmpty(), calendar.id, seriesId)
        }
    }

    private fun apply(calendar: Google_calendar, page: EventPage, full: Boolean, windowEnd: Long?): Int {
        var changed = 0
        database.transaction {
            if (full) queries.clearSeriesRules(calendar.id)
            val seen = mutableSetOf<String>()
            page.events.forEach { json ->
                val remote = json.toRemoteEvent() ?: return@forEach
                seen += remote.googleId
                val existing = queries.selectByGoogleId(calendar.id, remote.googleId).executeAsOneOrNull()
                when {
                    remote.cancelled -> {
                        queries.deleteGoogleEventImportBySource(calendar.google_id, remote.googleId)
                        val pending = existing?.pending
                        if (existing != null && pending != null && pending != PENDING_DELETE) {
                            detach(existing.id, existing.fields(), pending)
                        } else if (existing != null) {
                            queries.deleteEvent(existing.id)
                        }
                        if (existing != null) changed++
                    }

                    existing == null -> {
                        insertRemote(calendar.id, remote)
                        importSync.applyRemote(calendar.google_id, remote.toImportedOccurrence())
                        changed++
                    }

                    existing.etag == remote.etag -> {
                        // A failed push may have refreshed the cache before this download page arrived.
                        importSync.applyRemote(calendar.google_id, remote.toImportedOccurrence())
                    }

                    else -> {
                        val pending = existing.pending
                        if (pending != null) {
                            val conflict = conflictJson(existing.fields(), pending, ConflictReason.EDITED_ON_GOOGLE)
                            queries.setConflict(conflict.toString(), existing.id)
                        }
                        applyRemote(existing.id, remote)
                        importSync.applyRemote(calendar.google_id, remote.toImportedOccurrence())
                        changed++
                    }
                }
            }
            if (full) {
                queries
                    .selectSyncedGoogleIds(calendar.id)
                    .executeAsList()
                    .filter { it.google_id !in seen }
                    .forEach {
                        it.google_id?.let { googleId ->
                            queries.deleteGoogleEventImportBySource(calendar.google_id, googleId)
                        }
                        queries.deleteEvent(it.id)
                        changed++
                    }
            }
            queries.setSyncState(page.syncToken, windowEnd, now(), calendar.id)
        }
        return changed
    }

    private fun insertRemote(calendarId: String, remote: RemoteEvent) {
        val now = now()
        queries.insertEvent(
            id = ids.newId(),
            calendar_id = calendarId,
            google_id = remote.googleId,
            etag = remote.etag,
            title = remote.title,
            notes = remote.notes,
            location = remote.location,
            start_at = remote.startAt,
            end_at = remote.endAt,
            start_date = remote.startDate,
            end_date = remote.endDate,
            time_zone = remote.timeZone,
            busy = remote.busy.toLong(),
            recurring_id = remote.recurringId,
            guests = remote.guests.toLong(),
            can_edit = remote.canEdit.toLong(),
            link = remote.link,
            pending = null,
            created_at = now,
            updated_at = now,
        )
    }

    private fun applyRemote(id: String, remote: RemoteEvent) {
        queries.updateFromGoogle(
            etag = remote.etag,
            title = remote.title,
            notes = remote.notes,
            location = remote.location,
            start_at = remote.startAt,
            end_at = remote.endAt,
            start_date = remote.startDate,
            end_date = remote.endDate,
            time_zone = remote.timeZone,
            busy = remote.busy.toLong(),
            recurring_id = remote.recurringId,
            guests = remote.guests.toLong(),
            can_edit = remote.canEdit.toLong(),
            link = remote.link,
            updated_at = now(),
            id = id,
        )
    }

    private fun setAside(row: SelectGooglePending, reason: ConflictReason) {
        queries.setConflict(conflictJson(row.fields(), row.pending, reason).toString(), row.id)
    }

    private fun detach(id: String, fields: LocalEventFields, pending: String?) {
        queries.detachEvent(conflictJson(fields, pending, ConflictReason.DELETED_ON_GOOGLE).toString(), id)
    }

    private fun Google_event.fields() =
        LocalEventFields(title, notes, location, start_at, end_at, start_date, end_date, time_zone)

    private fun SelectGooglePending.fields() =
        LocalEventFields(title, notes, location, start_at, end_at, start_date, end_date, time_zone)

    private fun now(): Long = clock.now().toEpochMilliseconds()

    private enum class PushResult { DONE, CONFLICT }

    companion object {
        const val PENDING_CREATE = "CREATE"
        const val PENDING_UPDATE = "UPDATE"
        const val PENDING_DELETE = "DELETE"
        private val WRITER_ROLES = setOf("owner", "writer")
        private val CLIENT_ERRORS = setOf(400, 403)

        /** Past events kept for the calendar and the reviews; ahead, a little over a year. */
        private val WINDOW_BEHIND = 90.days
        private val WINDOW_AHEAD = 400.days

        /** The window moves forward once less than this is left ahead. */
        private val WINDOW_MARGIN = 300.days

        fun conflictJson(fields: LocalEventFields, pending: String?, reason: ConflictReason): JsonObject =
            buildJsonObject {
                put("reason", reason.name)
                put("pending", pending)
                put("title", fields.title)
                put("notes", fields.notes)
                put("location", fields.location)
                put("startAt", fields.startAt)
                put("endAt", fields.endAt)
                put("startDate", fields.startDate)
                put("endDate", fields.endDate)
                put("timeZone", fields.timeZone)
            }
    }
}

private fun Boolean.toLong(): Long = if (this) 1L else 0L

/** The RRULE lines of a Google series, one per line; empty for an event that does not repeat. */
internal fun JsonObject.ruleLines(): String =
    (this["recurrence"] as? JsonArray)
        ?.mapNotNull { it.jsonPrimitive.contentOrNull }
        ?.filter { it.isRule() }
        ?.joinToString("\n")
        .orEmpty()

private fun String.isRule(): Boolean = startsWith("RRULE:", ignoreCase = true)

/** EXDATE/RDATE refer to calendar dates too; move them with the series while keeping time, TZID and duration. */
private fun String.shiftExceptionDates(days: Int, zone: TimeZone): String {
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
    if (compact.length != 8 || compact.any { !it.isDigit() }) return this
    val date =
        runCatching {
            LocalDate(compact.substring(0, 4).toInt(), compact.substring(4, 6).toInt(), compact.substring(6, 8).toInt())
        }.getOrNull() ?: return this
    val suffix = drop(8)
    if (suffix.length == 8 && suffix.startsWith('T') && suffix.endsWith('Z')) {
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
