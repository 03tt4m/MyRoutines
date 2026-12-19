package it.matteopinna.myroutines.sync.calendar

import it.matteopinna.myroutines.core.calendar.GoogleColorLabels
import it.matteopinna.myroutines.core.storage.KeyValueStore
import it.matteopinna.myroutines.core.time.ZoneProvider
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import it.matteopinna.myroutines.database.SelectTaskCopyCandidates
import kotlinx.datetime.LocalDate
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock

/** Copies scheduled tasks to their selected calendar, with item and category destinations taking precedence. */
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
                report = planned(report, row, choices, today)
            }
        return report
    }

    /** A past occurrence drawn by a recurring event stays as it is, even once its series has ended. */
    private fun SelectTaskCopyCandidates.isPastOfSeries(today: String): Boolean =
        deleted_at == null && copy_hash?.startsWith(SERIES_MARK) == true && planned_date.orEmpty() < today

    private suspend fun planned(
        report: CopyReport,
        row: SelectTaskCopyCandidates,
        choices: TaskCopyChoices,
        today: LocalDate,
    ): CopyReport {
        val source = row.copySource(choices, today)
        val categories = source?.categoryIds.orEmpty()
        val destination =
            CategoryCalendars.destination(
                choices.categoryCalendars,
                categories,
                choices.events.calendar,
                choices.writable,
                choices.itemCalendars[row.id],
            )
        val color =
            choices.projects.copyColor(destination, source?.projectIds.orEmpty())
                ?: choices.events.color
                ?: GoogleColorLabels(settings).colorOf(categories)
        val copy =
            source?.takeIf { destination.isNotBlank() }?.let {
                EventCopies.copyOf(it, destination, includeBlocks = false, colorId = color)
            }
        return reconcile(report, row, copy, destination, choices)
    }

    private fun SelectTaskCopyCandidates.copySource(choices: TaskCopyChoices, today: LocalDate): CopySource? =
        source(zones, today, choices.events)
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
