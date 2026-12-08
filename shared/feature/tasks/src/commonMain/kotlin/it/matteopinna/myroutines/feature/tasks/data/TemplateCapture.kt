package it.matteopinna.myroutines.feature.tasks.data

import it.matteopinna.myroutines.core.checklist.ChecklistPlace
import it.matteopinna.myroutines.core.checklist.ChecklistTree
import it.matteopinna.myroutines.core.error.map
import it.matteopinna.myroutines.core.time.today
import it.matteopinna.myroutines.database.Checklist_item
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import it.matteopinna.myroutines.feature.tasks.domain.TaskState
import it.matteopinna.myroutines.feature.tasks.domain.TemplateDates
import it.matteopinna.myroutines.notifications.domain.ReminderSpec
import it.matteopinna.myroutines.notifications.domain.ReminderTarget
import it.matteopinna.myroutines.notifications.domain.ReminderTargetType
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.datetime.LocalDate
import it.matteopinna.myroutines.database.Task as TaskRow

/** Reads an existing task or project into the blueprint a template stores. */
internal class TemplateCapture(
    private val database: MyRoutinesDatabase,
    private val parts: TemplateParts,
) {
    fun openTasksOf(projectId: String): List<TaskRow> =
        database.taskQueries
            .selectForProject(projectId)
            .executeAsList()
            .filter { isOpen(it) }

    suspend fun remindersOf(vararg taskIds: String): Map<String, List<ReminderSpec>> =
        taskIds.associateWith { parts.reminders.observe(ReminderTarget(ReminderTargetType.TASK, it)).first() }

    fun project(
        projectId: String,
        today: LocalDate,
        open: List<TaskRow>,
        reminders: Map<String, List<ReminderSpec>>,
    ): ProjectBlueprint {
        val project = database.projectQueries.selectById(projectId).executeAsOne()
        val anchor = project.start_date?.let(LocalDate::parse) ?: today
        val milestones = database.projectMilestoneQueries.selectForProject(projectId).executeAsList()
        val milestoneIds = milestones.map { it.id }
        return ProjectBlueprint(
            objective = project.objective,
            notes = project.notes,
            priority = project.priority.toInt(),
            categoryId = project.category_id,
            color = project.color.toInt(),
            tagIds =
                database.labelQueries
                    .selectProjectTagLinks(projectId)
                    .executeAsList()
                    .filter { it.deleted_at == null }
                    .map { it.tag_id },
            fields = parts.fields.valuesOf(projectId),
            dueOffset = TemplateDates.offset(project.due_date?.let(LocalDate::parse), anchor),
            milestones =
                milestones.map {
                    val due = it.due_date?.let(LocalDate::parse)
                    MilestoneBlueprint(it.title, it.notes, TemplateDates.offset(due, anchor))
                },
            links =
                database.projectLinkQueries.selectForProject(projectId).executeAsList().map {
                    LinkBlueprint(it.kind, it.title, it.url, it.target_id)
                },
            tasks = open.map { task(it, anchor, reminders.getValue(it.id), milestoneIds) },
        )
    }

    fun task(
        row: TaskRow,
        anchor: LocalDate,
        reminders: List<ReminderSpec>,
        milestones: List<String>,
    ): TaskBlueprint {
        val rule =
            row.recurrence_id
                ?.let { database.taskRecurrenceQueries.selectById(it).executeAsOneOrNull() }
                ?.takeIf { it.deleted_at == null && it.ended_at == null }
                ?.toRule()
        return TaskBlueprint(
            title = row.title,
            notes = row.notes,
            completionRule = row.completion_rule,
            size = row.size,
            priority = row.priority.toInt(),
            asap = row.asap != 0L,
            tier = row.tier,
            estimateMinutes = row.estimate_minutes?.toInt(),
            context = row.context,
            energy = row.energy,
            categoryId = row.category_id,
            placeId = row.place_id,
            nextPlaceId = row.next_place_id,
            startOffset = TemplateDates.offset(row.start_date?.let(LocalDate::parse), anchor),
            earliestOffset = TemplateDates.offset(row.earliest_date?.let(LocalDate::parse), anchor),
            preferredOffset = TemplateDates.offset(row.preferred_date?.let(LocalDate::parse), anchor),
            estimateMinMinutes = row.estimate_min_minutes?.toInt(),
            estimateMaxMinutes = row.estimate_max_minutes?.toInt(),
            opportunistic = row.opportunistic != 0L,
            difficulty = row.difficulty?.toInt(),
            projectId = row.project_id,
            tagIds =
                database.labelQueries
                    .selectTaskTagLinks(row.id)
                    .executeAsList()
                    .filter { it.deleted_at == null }
                    .map { it.tag_id },
            dueOffset = TemplateDates.offset(row.due_date?.let(LocalDate::parse), anchor),
            hardDeadline = row.hard_deadline != 0L,
            plannedOffset = TemplateDates.offset(row.planned_date?.let(LocalDate::parse), anchor),
            checklist = checklistOf(row.id).map { it.title },
            checklistLayout = layoutOf(checklistOf(row.id)),
            subtasks =
                database.taskQueries
                    .selectChildren(row.id)
                    .executeAsList()
                    .filter(::isOpen)
                    .map { it.title },
            rule = rule?.let(RuleBlueprint::of),
            reminders = reminders.map(ReminderBlueprint::of),
            fields = parts.fields.valuesOf(row.id),
            milestone = row.milestone_id?.let(milestones::indexOf)?.takeIf { it >= 0 },
        )
    }

    private fun isOpen(row: TaskRow): Boolean = TaskState.fromStorage(row.state).isOpen

    /** In the order they are shown, so a parent is always listed before its entries. */
    private fun checklistOf(taskId: String): List<Checklist_item> {
        val items = database.checklistItemQueries.selectForTask(taskId).executeAsList()
        val byId = items.associateBy { it.id }
        val tree = ChecklistTree(items.map { ChecklistPlace(it.id, it.parent_id, it.section) })
        return tree.rows.map { byId.getValue(it.place.id) }
    }

    private fun layoutOf(items: List<Checklist_item>): List<ChecklistLayout> {
        val titles = items.associate { it.id to it.title }
        return items.map { ChecklistLayout(it.title, it.parent_id?.let(titles::get), it.section) }
    }
}
