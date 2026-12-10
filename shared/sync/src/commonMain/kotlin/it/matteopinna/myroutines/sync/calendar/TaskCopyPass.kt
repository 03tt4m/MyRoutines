package it.matteopinna.myroutines.sync.calendar

import it.matteopinna.myroutines.core.calendar.GoogleColorLabels
import it.matteopinna.myroutines.core.calendar.ProjectLabels
import it.matteopinna.myroutines.core.storage.KeyValueStore
import it.matteopinna.myroutines.core.time.ZoneProvider
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import it.matteopinna.myroutines.database.SelectTaskCopyCandidates
import kotlinx.coroutines.flow.first

/**
 * The tasks with a day and a time: the longer ones are copied like events to [target] (empty: general copy off,
 * they are left as they are), the short ones go to the calendar of the task events.
 */
internal class TaskCopyPass(
    private val database: MyRoutinesDatabase,
    private val settings: KeyValueStore,
    private val zones: ZoneProvider,
    private val reconciler: CopyReconciler,
) {
    private class Choices(
        val target: String,
        val writable: Set<String>,
        val rules: CopyRulePreferences,
        val categoryCalendars: Map<String, String>,
        val itemCalendars: Map<String, String>,
        val events: TaskEvents,
        val addresses: PlaceAddresses,
        val projects: ProjectColors,
    )

    suspend fun run(target: String, writable: Set<String>): CopyReport {
        val choices =
            Choices(
                target,
                writable,
                CopyRulePreferences.decode(settings.observe(CopySettings.RULES).first()),
                CategoryCalendars.decode(settings.observe(CopySettings.CATEGORY_CALENDARS).first()),
                CategoryCalendars.decode(settings.observe(CopySettings.ITEM_CALENDARS).first()),
                TaskEvents.load(settings),
                PlaceAddresses.load(database),
                ProjectColors.load(database, ProjectLabels(settings)),
            )
        var report = CopyReport()
        database.googleCopyQueries.selectTaskCopyCandidates().executeAsList().forEach { row ->
            report = if (row.isShort()) short(report, row, choices) else long(report, row, choices)
        }
        return report
    }

    private suspend fun short(report: CopyReport, row: SelectTaskCopyCandidates, choices: Choices): CopyReport {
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

    private suspend fun long(report: CopyReport, row: SelectTaskCopyCandidates, choices: Choices): CopyReport {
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

    private fun SelectTaskCopyCandidates.copySource(choices: Choices): CopySource? =
        source(zones)
            ?.let { it.copy(location = choices.addresses.resolve(it.location)) }
            ?.takeIf(choices.rules::shouldCopy)

    private suspend fun reconcile(
        report: CopyReport,
        row: SelectTaskCopyCandidates,
        copy: EventCopy?,
        destination: String,
        choices: Choices,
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
