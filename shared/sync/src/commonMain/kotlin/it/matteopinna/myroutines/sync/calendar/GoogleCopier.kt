package it.matteopinna.myroutines.sync.calendar

import it.matteopinna.myroutines.core.routine.RepeatUnit
import it.matteopinna.myroutines.core.routine.RoutineSchedule
import it.matteopinna.myroutines.core.storage.KeyValueStore
import it.matteopinna.myroutines.core.time.ZoneProvider
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import it.matteopinna.myroutines.database.SelectCopyCandidates
import it.matteopinna.myroutines.database.SelectRoutineCopyCandidates
import it.matteopinna.myroutines.database.SyncOperation
import it.matteopinna.myroutines.database.SyncOutbox
import it.matteopinna.myroutines.sync.config.DeviceDescription
import it.matteopinna.myroutines.sync.remote.CloudException
import kotlinx.coroutines.flow.first
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock
import kotlin.time.Instant

/** A device that may copy, as the election sees it. */
internal data class CopyDevice(
    val id: String,
    val ready: Boolean,
    val seenAt: Long,
    val createdAt: Long,
)

/** Who copies (ADR 0008, step 22e): one device at a time, the primary first and the others in cascade. */
internal object CopyElection {
    /**
     * The first device of [order] that is ready and was seen within [timeoutMs]; devices missing from the order
     * come after it, oldest first. Null when none qualifies.
     */
    fun copier(order: List<String>, devices: List<CopyDevice>, now: Long, timeoutMs: Long): String? {
        val byId = devices.associateBy { it.id }
        val ranked = order.mapNotNull { byId[it] } + devices.filter { it.id !in order }.sortedBy { it.createdAt }
        return ranked.firstOrNull { it.ready && now - it.seenAt <= timeoutMs }?.id
    }
}

/** Settings of the copy, shared by every device of the account. */
object CopySettings {
    /** Google id of the destination calendar; empty = copy off. */
    const val CALENDAR = "google_calendar.copy_calendar"
    const val BLOCKS = "google_calendar.copy_blocks"
    const val ROUTINES = "google_calendar.copy_routines"
    const val RULES = "google_calendar.copy_rules"

    /** Device ids, comma separated: the first is the primary. */
    const val ORDER = "google_calendar.copy_order"
    const val TIMEOUT_HOURS = "google_calendar.copy_timeout_hours"

    /** "1" while the copies are being removed from Google after the user asked to. */
    const val CLEANUP = "google_calendar.copy_cleanup"

    const val DEFAULT_TIMEOUT_HOURS = 24
    val keys = setOf(CALENDAR, BLOCKS, ROUTINES, RULES, ORDER, TIMEOUT_HOURS, CLEANUP)
}

/** What one copy pass did. */
internal data class CopyReport(
    val copied: Int = 0,
    val removed: Int = 0,
    val refused: Int = 0,
)

private operator fun CopyReport.plus(other: CopyReport) =
    CopyReport(copied + other.copied, removed + other.removed, refused + other.refused)

/**
 * Copies internal events to the chosen Google calendar, one way (ADR 0008, step 22e). Runs on every device with
 * Google Calendar: each one keeps its own presence row fresh; only the elected device writes to Google. The link
 * event-copy is the synced google_copy row, written in the same transaction as its outbox entry.
 */
internal class GoogleCopier(
    private val database: MyRoutinesDatabase,
    private val api: GoogleCalendarApi,
    private val outbox: SyncOutbox,
    private val settings: KeyValueStore,
    private val device: DeviceDescription,
    private val clock: Clock,
    private val zones: ZoneProvider,
) {
    private val queries get() = database.googleCopyQueries

    suspend fun run(): CopyReport {
        val target = settings.observe(CopySettings.CALENDAR).first().orEmpty()
        val cleanup = settings.observe(CopySettings.CLEANUP).first() == "1"
        if (target.isBlank() && !cleanup) return CopyReport()
        val now = now()
        val writable =
            database.googleCalendarQueries
                .selectCalendars()
                .executeAsList()
                .filter { it.access_role in WRITER_ROLES }
                .map { it.google_id }
                .toSet()
        val ready = if (target.isBlank()) writable.isNotEmpty() else target in writable
        announce(ready, now)
        if (!ready || !isCopier(now)) return CopyReport()
        return if (target.isBlank()) removeAll(writable) else copyTo(target, writable)
    }

    /** This device's presence: written when it changes, or every few hours so the others know it is alive. */
    private fun announce(ready: Boolean, now: Long) {
        val id = outbox.deviceId()
        val row = queries.selectDevice(id).executeAsOneOrNull()
        val fresh =
            row != null && row.deleted_at == null && (row.ready == 1L) == ready && row.name == device.name &&
                now - row.seen_at < HEARTBEAT_MS
        if (fresh) return
        database.transaction {
            queries.upsertDevice(id, device.name, device.platform, if (ready) 1L else 0L, now)
            recordDevice(id)
        }
    }

    private suspend fun isCopier(now: Long): Boolean {
        val order =
            settings
                .observe(CopySettings.ORDER)
                .first()
                .orEmpty()
                .split(',')
                .filter { it.isNotBlank() }
        val hours =
            settings.observe(CopySettings.TIMEOUT_HOURS).first()?.toIntOrNull()
                ?: CopySettings.DEFAULT_TIMEOUT_HOURS
        val devices =
            queries.selectDevices().executeAsList().map {
                CopyDevice(it.id, it.ready == 1L, it.seen_at, it.created_at)
            }
        return CopyElection.copier(order, devices, now, hours * HOUR_MS) == outbox.deviceId()
    }

    private suspend fun copyTo(target: String, writable: Set<String>): CopyReport {
        val blocks = settings.observe(CopySettings.BLOCKS).first() == "1"
        val rules = CopyRulePreferences.decode(settings.observe(CopySettings.RULES).first())
        var report = CopyReport()
        queries.selectCopyCandidates().executeAsList().forEach { row ->
            val source = row.source()
            val copy =
                if (row.deleted_at == null && rules.shouldCopy(source)) {
                    EventCopies.copyOf(source, target, blocks)
                } else {
                    null
                }
            val current = row.copy_calendar_id
            report =
                when {
                    copy != null && current == target && row.copy_hash == copy.hash -> {
                        report
                    }

                    copy != null -> {
                        tryOn(report) {
                            if (current != null && current != target && current in writable) {
                                api.delete(current, copy.googleId, notifyGuests = false)
                            }
                            api.upsert(target, copy.googleId, copy.body)
                            saveCopy(row.id, target, copy.hash)
                            report.copy(copied = report.copied + 1)
                        }
                    }

                    current != null -> {
                        tryOn(report) {
                            remove(row.id, current, writable)
                            report.copy(removed = report.removed + 1)
                        }
                    }

                    else -> {
                        report
                    }
                }
        }
        val routines = copyRoutinesTo(target, writable, settings.observe(CopySettings.ROUTINES).first() == "1")
        return report + routines
    }

    private suspend fun copyRoutinesTo(target: String, writable: Set<String>, enabled: Boolean): CopyReport {
        var report = CopyReport()
        database.googleCopyQueries.selectRoutineCopyCandidates().executeAsList().forEach { row ->
            val copy = if (row.deleted_at == null && enabled) row.routineCopy(target) else null
            val copyId = routineCopyKey(row.id)
            val current = row.copy_calendar_id
            report =
                when {
                    copy != null && current == target && row.copy_hash == copy.hash -> {
                        report
                    }

                    copy != null -> {
                        tryOn(report) {
                            if (current != null && current != target && current in writable) {
                                api.delete(current, EventCopies.googleId(row.id), notifyGuests = false)
                            }
                            api.upsert(target, EventCopies.googleId(row.id), copy.body)
                            saveCopy(copyId, target, copy.hash)
                            report.copy(copied = report.copied + 1)
                        }
                    }

                    current != null -> {
                        tryOn(report) {
                            remove(copyId, current, writable)
                            report.copy(removed = report.removed + 1)
                        }
                    }

                    else -> {
                        report
                    }
                }
        }
        return report
    }

    private suspend fun removeAll(writable: Set<String>): CopyReport {
        var report = CopyReport()
        queries
            .selectLiveCopies()
            .executeAsList()
            .map { row -> row.id to row.calendar_id }
            .forEach { (id, calendar) ->
                report =
                    tryOn(report) {
                        remove(id, calendar, writable)
                        report.copy(removed = report.removed + 1)
                    }
            }
        if (report.refused == 0 &&
            queries.countLiveCopies().executeAsOne() == 0L
        ) {
            settings.put(CopySettings.CLEANUP, "")
        }
        return report
    }

    /** A copy in a calendar this device cannot reach is forgotten: the user can remove it from Google. */
    private suspend fun remove(eventId: String, calendar: String, writable: Set<String>) {
        if (calendar in writable) api.delete(calendar, googleIdForCopy(eventId), notifyGuests = false)
        database.transaction {
            queries.markCopyDeleted(now(), eventId)
            recordCopy(eventId)
        }
    }

    /** Google refusing one event (400, 403) skips it for this pass; anything else stops the pass. */
    private suspend fun tryOn(report: CopyReport, action: suspend () -> CopyReport): CopyReport =
        try {
            action()
        } catch (error: CloudException.Server) {
            if (error.status != HTTP_BAD_REQUEST && error.status != HTTP_FORBIDDEN) throw error
            report.copy(refused = report.refused + 1)
        }

    private fun saveCopy(eventId: String, calendar: String, hash: String) {
        database.transaction {
            queries.upsertCopy(eventId, calendar, hash, now())
            recordCopy(eventId)
        }
    }

    private fun recordCopy(id: String) {
        val row = queries.selectCopy(id).executeAsOne()
        outbox.record(
            "google_copy",
            id,
            row.version,
            if (row.deleted_at == null) SyncOperation.UPSERT else SyncOperation.DELETE,
            """{"id":"$id"}""",
        )
    }

    private fun recordDevice(id: String) {
        val row = queries.selectDevice(id).executeAsOne()
        outbox.record("google_copy_device", id, row.version, SyncOperation.UPSERT, """{"id":"$id"}""")
    }

    private fun googleIdForCopy(id: String): String =
        if (id.startsWith(ROUTINE_COPY_PREFIX)) {
            EventCopies.googleId(id.removePrefix(ROUTINE_COPY_PREFIX))
        } else {
            EventCopies.googleId(id)
        }

    private fun SelectCopyCandidates.source() =
        CopySource(
            id = id,
            title = title,
            notes = notes,
            location = location,
            kind = kind,
            startDate = start_date,
            startMinute = start_minute,
            endDate = end_date,
            endMinute = end_minute,
            timeZone = time_zone,
            recurrence = recurrence,
            interval = repeat_interval,
            days = repeat_days,
            until = repeat_until,
            excludedDates = excluded_dates,
            projectIds = listOfNotNull(calendar_project_id.takeIf(String::isNotBlank), task_project_id).toSet(),
            categoryIds =
                listOfNotNull(calendar_project_category_id, task_category_id, task_project_category_id).toSet(),
        )

    private fun SelectRoutineCopyCandidates.routineCopy(target: String): EventCopy? {
        val preferred = preferred_minute ?: return null
        val schedule = RoutineSchedule.fromStorage(days, repeat_unit, repeat_interval, anchor_day, excluded_dates)
        if (!schedule.isScheduled || chosen_step_count == 0L || missing_estimates > 0L ||
            duration_minutes <= 0L
        ) {
            return null
        }
        val zone = zones.current()
        // Step 4b: a repetition every N weeks or days counts from its anchor, as in the app.
        val anchor = schedule.anchor ?: Instant.fromEpochMilliseconds(created_at).toLocalDateTime(zone).date
        val start =
            when {
                schedule.unit == RepeatUnit.DAY -> {
                    anchor
                }

                else -> {
                    val firstWeekday = DayOfWeek.entries.first { it in schedule.days }
                    val monday =
                        if (schedule.interval ==
                            1
                        ) {
                            ROUTINE_ANCHOR
                        } else {
                            anchor.minus(anchor.dayOfWeek.ordinal, DateTimeUnit.DAY)
                        }
                    monday.plus(firstWeekday.ordinal, DateTimeUnit.DAY)
                }
            }
        val endMinuteTotal = preferred + duration_minutes
        val end = start.plus((endMinuteTotal / MINUTES_PER_DAY).toInt(), DateTimeUnit.DAY)
        val source =
            CopySource(
                id = id,
                title = title,
                notes = notes,
                location = "",
                kind = "EVENT",
                startDate = start.toString(),
                startMinute = preferred,
                endDate = end.toString(),
                endMinute = endMinuteTotal % MINUTES_PER_DAY,
                timeZone = zone.id,
                recurrence = if (schedule.unit == RepeatUnit.DAY) "DAILY" else "WEEKLY",
                interval = schedule.interval.toLong(),
                days = if (schedule.unit == RepeatUnit.DAY) 0L else schedule.storedDays().toLong(),
                until = null,
                excludedDates = schedule.storedExcluded(),
            )
        return EventCopies.copyOf(source, target, includeBlocks = false)
    }

    private fun routineCopyKey(id: String): String = ROUTINE_COPY_PREFIX + id

    private fun now(): Long = clock.now().toEpochMilliseconds()

    private companion object {
        val WRITER_ROLES = setOf("owner", "writer")
        const val HOUR_MS = 60 * 60 * 1000L
        const val HEARTBEAT_MS = 6 * HOUR_MS
        const val HTTP_BAD_REQUEST = 400
        const val HTTP_FORBIDDEN = 403
        const val ROUTINE_COPY_PREFIX = "routine:"
        const val MINUTES_PER_DAY = 24L * 60
        val ROUTINE_ANCHOR = LocalDate(2000, 1, 3) // Monday: stable DTSTART so the copy does not shift daily.
    }
}
