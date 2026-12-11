package it.matteopinna.myroutines.sync.calendar

import it.matteopinna.myroutines.core.calendar.GoogleColorLabels
import it.matteopinna.myroutines.core.storage.KeyValueStore
import it.matteopinna.myroutines.core.time.ZoneProvider
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import it.matteopinna.myroutines.database.SelectTaskCopyCandidates
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock

/**
 * The tasks with a day and a time: the longer ones are copied like events to [target] (empty: general copy off,
 * they are left as they are), the short ones go to the calendar of the task events.
 */
internal class TaskCopyPass(
    private val database: MyRoutinesDatabase,
    private val settings: KeyValueStore,
    private val zones: ZoneProvider,
    private val reconciler: CopyReconciler,
    private val seriesPass: SeriesCopyPass,
    private val clock: Clock,
) {
    suspend fun run(target: String, writable: Set<String>): CopyReport {
        val choices = TaskCopyChoices.load(database, settings, target, writable)
        val today = clock.now().toLocalDateTime(zones.current()).date
        val looks = SeriesLooks(database, zones, choices, GoogleColorLabels(settings))
        val series = seriesPass.run(looks, writable, today, zones.current())
        var report = series.report
        database.googleCopyQueries
            .selectTaskCopyCandidates()
            .executeAsList()
            .filterNot { it.id in series.claimed || it.isPastOfSeries(today.toString()) }
            .forEach { row ->
                report = if (row.isShort()) short(report, row, choices) else long(report, row, choices)
            }
        return report
    }

    /** A past occurrence drawn by a recurring event stays as it is, even once its series has ended. */
    private fun SelectTaskCopyCandidates.isPastOfSeries(today: String): Boolean =
        deleted_at == null && copy_hash?.startsWith(SERIES_MARK) == true && planned_date.orEmpty() < today

    private suspend fun short(report: CopyReport, row: SelectTaskCopyCandidates, choices: TaskCopyChoices): CopyReport {
        val events = choices.events
        // A calendar that cannot be written now: wait rather than remove.
        if (events.calendar.isNotBlank() && events.calendar !in choices.writable) return report
        val source = row.copySource(choices).takeIf { events.calendar.isNotBlank() }
        val copy =
            source?.let {
                val named = it.copy(title = events.prefix + it.title)
                val color = choices.projects.copyColor(events.calendar, named.projectIds) ?: events.color
                EventCopies.copyOf(named, events.calendar, includeBlocks = false, colorId = color)
            }
        return reconcile(report, row, copy, events.calendar, choices)
    }

    private suspend fun long(report: CopyReport, row: SelectTaskCopyCandidates, choices: TaskCopyChoices): CopyReport {
        if (choices.target.isBlank()) return report
        val source = row.copySource(choices)
        val categories = source?.categoryIds.orEmpty()
        val destination =
            CategoryCalendars.destination(
                choices.categoryCalendars,
                categories,
                choices.target,
                choices.writable,
                choices.itemCalendars[row.id],
            )
        val color =
            choices.projects.copyColor(destination, source?.projectIds.orEmpty())
                ?: GoogleColorLabels(settings).colorOf(categories)
        val copy = source?.let { EventCopies.copyOf(it, destination, includeBlocks = false, colorId = color) }
        return reconcile(report, row, copy, destination, choices)
    }

    private fun SelectTaskCopyCandidates.copySource(choices: TaskCopyChoices): CopySource? =
        source(zones)
            ?.let { it.copy(location = choices.addresses.resolve(it.location)) }
            ?.takeIf(choices.rules::shouldCopy)

    private suspend fun reconcile(
        report: CopyReport,
        row: SelectTaskCopyCandidates,
        copy: EventCopy?,
        destination: String,
        choices: TaskCopyChoices,
    ): CopyReport =
        reconciler.reconcile(
            report,
            TASK_COPY_PREFIX + row.id,
            copy,
            EventCopies.googleId(row.id),
            row.copy_calendar_id,
            row.copy_hash,
            destination,
            choices.writable,
        )
}
