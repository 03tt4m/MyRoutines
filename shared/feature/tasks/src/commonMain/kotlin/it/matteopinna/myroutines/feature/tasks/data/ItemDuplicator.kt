package it.matteopinna.myroutines.feature.tasks.data

import it.matteopinna.myroutines.database.MyRoutinesDatabase
import it.matteopinna.myroutines.notifications.domain.ReminderSpec
import kotlinx.datetime.LocalDate
import it.matteopinna.myroutines.database.Task as TaskRow

/**
 * A duplicate is a template used at once and never saved: the item is read relative to its earliest date and
 * built again from the new one. Runs inside the caller's transaction.
 */
internal class ItemDuplicator(
    private val database: MyRoutinesDatabase,
    private val capture: TemplateCapture,
    private val tasks: TemplateTaskBuilder,
    private val projects: TemplateProjectBuilder,
) {
    fun task(
        taskId: String,
        title: String,
        date: LocalDate,
        reminders: List<ReminderSpec>,
    ): Built {
        val row = database.taskQueries.selectById(taskId).executeAsOne()
        val anchor = datesOf(row).minOrNull() ?: date
        val milestones = row.project_id?.let(::milestonesOf).orEmpty()
        val blueprint = capture.task(row, anchor, reminders, milestones).copy(title = title.trim())
        val project = row.project_id?.takeIf(tasks::projectExists)
        val milestone = blueprint.milestone?.let(milestones::getOrNull)
        // A copy of a task without dates gets the chosen one as its planned day.
        val dated = if (datesOf(row).isEmpty()) blueprint.copy(plannedOffset = 0) else blueprint
        return tasks.task(dated, project, milestone, date)
    }

    fun project(
        projectId: String,
        name: String,
        start: LocalDate,
        open: List<TaskRow>,
        reminders: Map<String, List<ReminderSpec>>,
    ): Built {
        val row = database.projectQueries.selectById(projectId).executeAsOne()
        val anchor =
            row.start_date?.let(LocalDate::parse)
                ?: (listOfNotNull(row.due_date?.let(LocalDate::parse)) + open.flatMap(::datesOf)).minOrNull()
                ?: start
        // The capture takes the project's own start date first; the anchor covers a project without one.
        val blueprint = capture.project(projectId, anchor, open, reminders)
        return projects.build(blueprint, templateName = null, name = name, start = start)
    }

    private fun milestonesOf(projectId: String): List<String> =
        database.projectMilestoneQueries
            .selectForProject(projectId)
            .executeAsList()
            .map { it.id }

    private fun datesOf(row: TaskRow): List<LocalDate> =
        listOfNotNull(row.start_date, row.earliest_date, row.preferred_date, row.planned_date, row.due_date)
            .map(LocalDate::parse)
}
