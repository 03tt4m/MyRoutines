package it.matteopinna.myroutines.sync.calendar

import it.matteopinna.myroutines.core.calendar.GoogleColorLabels
import it.matteopinna.myroutines.core.calendar.ProjectLabels
import it.matteopinna.myroutines.core.storage.KeyValueStore
import it.matteopinna.myroutines.core.task.TaskSeriesCalendar
import it.matteopinna.myroutines.core.time.ZoneProvider
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import it.matteopinna.myroutines.database.SyncOutbox
import it.matteopinna.myroutines.sync.config.DeviceDescription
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
    series: TaskSeriesCalendar = TaskSeriesCalendar.NONE,
    private val presence: CopyPresence = CopyPresence(database, outbox, settings, device),
) {
    private val queries get() = database.googleCopyQueries
    private val links = CopyLinks(database, api, outbox, clock)
    private val reconciler = CopyReconciler(api, links)
    private val seriesPass = SeriesCopyPass(database, series, api, links, reconciler)
    private val taskPass = TaskCopyPass(database, settings, zones, reconciler, seriesPass, clock)

    val deletions = TaskCopyDeletions(database, outbox, presence, clock, zones, api)

    suspend fun run(distributedWriter: Boolean = false): CopyReport {
        val target = settings.observe(CopySettings.CALENDAR).first().orEmpty()
        val events = TaskEvents.load(settings, fallback = target).calendar
        val cleanup = settings.observe(CopySettings.CLEANUP).first() == "1"
        // Task events just turned off still have to be removed.
        val off = target.isBlank() && events.isBlank()
        if (off && !cleanup && !hasTaskCopies()) return CopyReport()
        val now = now()
        val writable =
            database.googleCalendarQueries
                .selectCalendars()
                .executeAsList()
                .filter { it.access_role in WRITER_ROLES }
                .map { it.google_id }
                .toSet()
        val requiredCalendars = setOf(target, events).filter(String::isNotBlank)
        val ready = if (requiredCalendars.isEmpty()) writable.isNotEmpty() else requiredCalendars.all { it in writable }
        presence.announce(ready, now)
        if (!canWrite(ready, distributedWriter, now)) return CopyReport()
        return when {
            off && cleanup -> removeAll(writable)
            target.isBlank() -> taskPass.run(target, writable)
            else -> copyTo(target, writable)
        }
    }

    private fun hasTaskCopies(): Boolean =
        queries
            .selectLiveCopies()
            .executeAsList()
            .any {
                val ofTask = it.id.startsWith(TASK_COPY_PREFIX) || it.id.startsWith(SERIES_COPY_PREFIX)
                ofTask && !database.isConvertedCommitment(it.id)
            }

    private suspend fun canWrite(ready: Boolean, distributedWriter: Boolean, now: Long): Boolean {
        if (!ready || presence.isExcluded()) return false
        return distributedWriter || presence.isCopier(now)
    }

    private suspend fun copyTo(target: String, writable: Set<String>): CopyReport {
        val blocks = settings.observe(CopySettings.BLOCKS).first() == "1"
        val rules = CopyRulePreferences.decode(settings.observe(CopySettings.RULES).first())
        val calendars = CategoryCalendars.decode(settings.observe(CopySettings.CATEGORY_CALENDARS).first())
        val chosen = CategoryCalendars.decode(settings.observe(CopySettings.ITEM_CALENDARS).first())
        val colors = GoogleColorLabels(settings)
        val projectColors = ProjectColors.load(database, ProjectLabels(settings))
        val trips =
            TripCopy(
                settings.observe(CopySettings.TRAVEL_CALENDAR).first().orEmpty(),
                settings.observe(CopySettings.TRAVEL_COLOR).first(),
            )
        var report = CopyReport()
        val addresses = PlaceAddresses.load(database)
        queries.selectCopyCandidates().executeAsList().forEach { row ->
            val source = row.source().let { it.copy(location = addresses.resolve(it.location)) }
            // A task's block is its day and time: it goes even with blocks off, unless the task has its own copy.
            val ofTask = row.task_id != null
            val doubled = ofTask && row.task_planned_minute != null
            val trip = source.kind == "TRAVEL"
            val destination =
                trips.calendar.takeIf { trip && it in writable }
                    ?: CategoryCalendars.destination(calendars, source.categoryIds, target, writable, chosen[row.id])
            val color =
                trips.color.takeIf { trip && !it.isNullOrBlank() }
                    ?: projectColors.copyColor(destination, source.projectIds)
                    ?: colors.colorOf(source.categoryIds)
            val copy =
                if (row.deleted_at == null && !doubled && rules.shouldCopy(source)) {
                    // An approved trip goes to Google even with blocks off.
                    EventCopies.copyOf(source, destination, blocks || ofTask || trip, color)
                } else {
                    null
                }
            report =
                reconciler.reconcile(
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
        return report + routines + taskPass.run(target, writable)
    }

    private suspend fun copyRoutinesTo(target: String, writable: Set<String>, enabled: Boolean): CopyReport {
        var report = CopyReport()
        database.googleCopyQueries.selectRoutineCopyCandidates().executeAsList().forEach { row ->
            val copy = if (row.deleted_at == null && enabled) row.routineCopy(target, zones) else null
            val key = routineCopyKey(row.id)
            val googleId = EventCopies.googleId(row.id)
            report =
                reconciler.reconcile(report, key, copy, googleId, row.copy_calendar_id, row.copy_hash, target, writable)
        }
        return report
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
                    reconciler.tryOn(report, id) {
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

    private fun routineCopyKey(id: String): String = ROUTINE_COPY_PREFIX + id

    private fun now(): Long = clock.now().toEpochMilliseconds()

    private companion object {
        val WRITER_ROLES = setOf("owner", "writer")
    }
}
