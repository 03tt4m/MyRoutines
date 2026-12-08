package it.matteopinna.myroutines.feature.tasks.data

import it.matteopinna.myroutines.core.time.ZoneProvider
import it.matteopinna.myroutines.core.time.today
import it.matteopinna.myroutines.core.work.Energy
import it.matteopinna.myroutines.core.work.WorkContext
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import it.matteopinna.myroutines.feature.tasks.domain.DIFFICULTY_RANGE
import it.matteopinna.myroutines.feature.tasks.domain.Priority
import it.matteopinna.myroutines.feature.tasks.domain.TaskDetails
import it.matteopinna.myroutines.feature.tasks.domain.TaskSize
import it.matteopinna.myroutines.feature.tasks.domain.TemplateDates
import it.matteopinna.myroutines.feature.tasks.domain.Tier
import it.matteopinna.myroutines.notifications.domain.ReminderSpec
import kotlinx.datetime.LocalDate
import kotlin.time.Clock

/** What a transaction built: the new item, reminders still to set and occurrences still to ring. */
internal class Built(
    val id: String,
    val reminders: List<Pair<String, List<ReminderSpec>>>,
    val occurrences: List<CreatedOccurrence>,
)

/** Turns blueprints into new, independent tasks. Runs inside the caller's transaction. */
internal class TemplateTaskBuilder(
    private val database: MyRoutinesDatabase,
    private val parts: TemplateParts,
    private val clock: Clock,
    private val zones: ZoneProvider,
) {
    /** Task, subtasks, checklist, tags, values and series, inside the transaction. */
    fun task(
        blueprint: TaskBlueprint,
        projectId: String?,
        milestoneId: String?,
        anchor: LocalDate,
        templateId: String? = null,
        repeat: RepeatWindow? = null,
    ): Built {
        val now = clock.now().toEpochMilliseconds()
        val taskId =
            parts.tasks.shared.insertTask(detailsOf(blueprint, projectId, milestoneId, anchor), parentId = null)
        addChecklist(taskId, blueprint)
        blueprint.subtasks.filter { it.isNotBlank() }.forEach {
            parts.tasks.shared.insertTask(TaskDetails(title = it), taskId)
        }
        if (blueprint.completionRule.isNotEmpty()) {
            database.taskQueries.copyCompletionRule(rule = blueprint.completionRule, id = taskId)
            parts.tasks.shared.recordTask(taskId)
        }
        templateId?.let {
            database.taskQueries.setTemplate(templateId = it, id = taskId)
            parts.tasks.shared.recordTask(taskId)
        }
        parts.labels.linkTaskTags(taskId, blueprint.tagIds.toSet(), now)
        blueprint.fields.forEach { (field, value) -> parts.fields.writeValue(field, taskId, value, now) }
        val occurrences = startSeries(blueprint, taskId, anchor, repeat)
        val specs = blueprint.reminders.mapNotNull { it.toSpec() }
        return Built(taskId, listOf(taskId to specs).filter { it.second.isNotEmpty() }, occurrences)
    }

    private fun detailsOf(
        blueprint: TaskBlueprint,
        projectId: String?,
        milestoneId: String?,
        anchor: LocalDate,
    ): TaskDetails =
        TaskDetails(
            title = blueprint.title,
            notes = blueprint.notes,
            priority = Priority.fromLevel(blueprint.priority.toLong()),
            asap = blueprint.asap,
            dueDate = TemplateDates.dateAt(blueprint.dueOffset, anchor),
            hardDeadline = blueprint.hardDeadline && blueprint.dueOffset != null,
            plannedDate = TemplateDates.dateAt(blueprint.plannedOffset, anchor),
            estimateMinutes = blueprint.estimateMinutes,
            projectId = projectId,
            categoryId = blueprint.categoryId?.takeIf(::categoryExists),
            tier = blueprint.tier?.let(Tier::fromStorage) ?: Tier.TARGET,
            context = WorkContext.fromStorage(blueprint.context),
            energy = Energy.fromStorage(blueprint.energy),
            milestoneId = milestoneId,
            placeId = blueprint.placeId,
            nextPlaceId = blueprint.nextPlaceId,
            startDate = TemplateDates.dateAt(blueprint.startOffset, anchor),
            preferredDate = TemplateDates.dateAt(blueprint.preferredOffset, anchor),
            estimateMinMinutes = blueprint.estimateMinMinutes,
            estimateMaxMinutes = blueprint.estimateMaxMinutes,
            opportunistic = blueprint.opportunistic,
            difficulty = blueprint.difficulty?.takeIf { it in DIFFICULTY_RANGE },
            earliestDate = TemplateDates.dateAt(blueprint.earliestOffset, anchor),
            size = TaskSize.fromStorage(blueprint.size),
        )

    private fun startSeries(
        blueprint: TaskBlueprint,
        taskId: String,
        anchor: LocalDate,
        repeat: RepeatWindow?,
    ): List<CreatedOccurrence> {
        val stored = blueprint.rule?.toRule() ?: return emptyList()
        val row = database.taskQueries.selectById(taskId).executeAsOne()
        val start = (row.due_date ?: row.planned_date)?.let(LocalDate::parse) ?: anchor
        val rule = repeat?.limit(stored, start) ?: stored
        if (rule.validate(start) != null) return emptyList()
        return parts.recurrences.setRule(row, rule, clock.today(zones.current()))
    }

    fun projectExists(id: String) =
        database.projectQueries
            .selectById(id)
            .executeAsOneOrNull()
            ?.let { it.deleted_at == null } == true

    fun categoryExists(id: String) =
        database.labelQueries
            .selectCategory(id)
            .executeAsOneOrNull()
            ?.let { it.deleted_at == null } == true

    private fun addChecklist(taskId: String, blueprint: TaskBlueprint) {
        val layouts = blueprint.checklistLayout.toMutableList()
        val added = mutableMapOf<String, Pair<String, String>>()
        blueprint.checklist.filter { it.isNotBlank() }.forEach { title ->
            val layout = layouts.firstOrNull { it.title == title }?.also(layouts::remove)
            val section = layout?.section.orEmpty()
            val parent =
                layout
                    ?.parent
                    ?.let(added::get)
                    ?.takeIf { it.second == section }
                    ?.first
            added[title] = parts.tasks.shared.insertChecklistItem(taskId, title, parent, section) to section
        }
    }
}
