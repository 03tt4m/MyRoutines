package it.matteopinna.myroutines.sync.calendar

import it.matteopinna.myroutines.core.storage.KeyValueStore
import it.matteopinna.myroutines.core.time.ZoneProvider
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import it.matteopinna.myroutines.database.SyncOutbox
import it.matteopinna.myroutines.sync.config.DeviceDescription
import it.matteopinna.myroutines.sync.remote.CloudException
import kotlinx.coroutines.flow.first
import kotlin.time.Clock

internal const val ROUTINE_COPY_PREFIX = "routine:"

/**
 * Copies internal events to the chosen Google calendar, one way (ADR 0008, step 22e). Runs on every device with
 * Google Calendar: each one keeps its own presence row fresh; only the elected device writes to Google. The link
 * event-copy is the synced google_copy row, written in the same transaction as its outbox entry.
 */
internal class GoogleCopier(
    private val database: MyRoutinesDatabase,
    private val api: GoogleCalendarApi,
    outbox: SyncOutbox,
    private val settings: KeyValueStore,
    device: DeviceDescription,
    private val clock: Clock,
    private val zones: ZoneProvider,
) {
    private val queries get() = database.googleCopyQueries
    private val presence = CopyPresence(database, outbox, settings, device)
    private val links = CopyLinks(database, api, outbox, clock)

    val deletions = TaskCopyDeletions(database, outbox, presence, clock)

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
        presence.announce(ready, now)
        if (!ready || !presence.isCopier(now)) return CopyReport()
        return if (target.isBlank()) removeAll(writable) else copyTo(target, writable)
    }

    private suspend fun copyTo(target: String, writable: Set<String>): CopyReport {
        val blocks = settings.observe(CopySettings.BLOCKS).first() == "1"
        val rules = CopyRulePreferences.decode(settings.observe(CopySettings.RULES).first())
        val calendars = CategoryCalendars.decode(settings.observe(CopySettings.CATEGORY_CALENDARS).first())
        val chosen = CategoryCalendars.decode(settings.observe(CopySettings.ITEM_CALENDARS).first())
        var report = CopyReport()
        queries.selectCopyCandidates().executeAsList().forEach { row ->
            val source = row.source()
            // A task's block is its day and time: it goes even with blocks off, unless the task has its own copy.
            val ofTask = row.task_id != null
            val doubled = ofTask && row.task_planned_minute != null
            val destination =
                CategoryCalendars.destination(calendars, source.categoryIds, target, writable, chosen[row.id])
            val copy =
                if (row.deleted_at == null && !doubled && rules.shouldCopy(source)) {
                    EventCopies.copyOf(source, destination, blocks || ofTask)
                } else {
                    null
                }
            report =
                reconcile(
                    report,
                    row.id,
                    copy,
                    copy?.googleId,
                    row.copy_calendar_id,
                    row.copy_hash,
                    destination,
                    writable,
                )
        }
        val routines = copyRoutinesTo(target, writable, settings.observe(CopySettings.ROUTINES).first() == "1")
        return report + routines + copyTasksTo(target, writable, rules, calendars, chosen)
    }

    /** Tasks with a duration at a fixed time; their copy rules are those of events. */
    private suspend fun copyTasksTo(
        target: String,
        writable: Set<String>,
        rules: CopyRulePreferences,
        calendars: Map<String, String>,
        chosen: Map<String, String>,
    ): CopyReport {
        var report = CopyReport()
        queries.selectTaskCopyCandidates().executeAsList().forEach { row ->
            val source = row.source(zones)?.takeIf(rules::shouldCopy)
            val categories = source?.categoryIds.orEmpty()
            val destination = CategoryCalendars.destination(calendars, categories, target, writable, chosen[row.id])
            val copy = source?.let { EventCopies.copyOf(it, destination, includeBlocks = false) }
            val key = TASK_COPY_PREFIX + row.id
            val googleId = EventCopies.googleId(row.id)
            report = reconcile(report, key, copy, googleId, row.copy_calendar_id, row.copy_hash, destination, writable)
        }
        return report
    }

    private suspend fun copyRoutinesTo(target: String, writable: Set<String>, enabled: Boolean): CopyReport {
        var report = CopyReport()
        database.googleCopyQueries.selectRoutineCopyCandidates().executeAsList().forEach { row ->
            val copy = if (row.deleted_at == null && enabled) row.routineCopy(target, zones) else null
            val key = routineCopyKey(row.id)
            val googleId = EventCopies.googleId(row.id)
            report = reconcile(report, key, copy, googleId, row.copy_calendar_id, row.copy_hash, target, writable)
        }
        return report
    }

    /** Brings one copy in line with [copy]: written, moved, removed or left as it is. Adds the outcome to [report]. */
    private suspend fun reconcile(
        report: CopyReport,
        key: String,
        copy: EventCopy?,
        googleId: String?,
        current: String?,
        currentHash: String?,
        target: String,
        writable: Set<String>,
    ): CopyReport =
        when {
            copy != null && current == target && currentHash == copy.hash -> {
                report
            }

            copy != null -> {
                val id = requireNotNull(googleId)
                tryOn(report) {
                    if (current != null && current != target && current in writable) {
                        api.delete(current, id, notifyGuests = false)
                    }
                    api.upsert(target, id, copy.body)
                    links.save(key, target, copy.hash)
                    report.copy(copied = report.copied + 1)
                }
            }

            current != null -> {
                tryOn(report) {
                    links.remove(key, current, writable)
                    report.copy(removed = report.removed + 1)
                }
            }

            else -> {
                report
            }
        }

    private suspend fun removeAll(writable: Set<String>): CopyReport {
        var report = CopyReport()
        queries
            .selectLiveCopies()
            .executeAsList()
            // A converted commitment's link is not a copy: its event stays.
            .filterNot { row -> database.isConvertedCommitment(row.id) }
            .map { row -> row.id to row.calendar_id }
            .forEach { (id, calendar) ->
                report =
                    tryOn(report) {
                        links.remove(id, calendar, writable)
                        report.copy(removed = report.removed + 1)
                    }
            }
        if (report.refused == 0 &&
            queries.selectLiveCopies().executeAsList().all { database.isConvertedCommitment(it.id) }
        ) {
            settings.put(CopySettings.CLEANUP, "")
        }
        return report
    }

    /** Google refusing one event (400, 403) skips it for this pass; anything else stops the pass. */
    private suspend fun tryOn(report: CopyReport, action: suspend () -> CopyReport): CopyReport =
        try {
            action()
        } catch (error: CloudException.Server) {
            if (error.status != HTTP_BAD_REQUEST && error.status != HTTP_FORBIDDEN) throw error
            report.copy(refused = report.refused + 1)
        }

    private fun routineCopyKey(id: String): String = ROUTINE_COPY_PREFIX + id

    private fun now(): Long = clock.now().toEpochMilliseconds()

    private companion object {
        val WRITER_ROLES = setOf("owner", "writer")
        const val HTTP_BAD_REQUEST = 400
        const val HTTP_FORBIDDEN = 403
    }
}
