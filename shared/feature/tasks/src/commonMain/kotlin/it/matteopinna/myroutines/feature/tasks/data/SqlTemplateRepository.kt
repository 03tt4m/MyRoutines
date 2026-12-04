package it.matteopinna.myroutines.feature.tasks.data

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import it.matteopinna.myroutines.core.coroutines.AppDispatchers
import it.matteopinna.myroutines.core.error.AppError
import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.core.error.map
import it.matteopinna.myroutines.core.id.IdGenerator
import it.matteopinna.myroutines.core.time.ZoneProvider
import it.matteopinna.myroutines.core.time.today
import it.matteopinna.myroutines.core.work.Energy
import it.matteopinna.myroutines.core.work.WorkContext
import it.matteopinna.myroutines.database.Item_template
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import it.matteopinna.myroutines.database.SyncOperation
import it.matteopinna.myroutines.database.SyncOutbox
import it.matteopinna.myroutines.database.write
import it.matteopinna.myroutines.feature.tasks.domain.DIFFICULTY_RANGE
import it.matteopinna.myroutines.feature.tasks.domain.ItemTemplate
import it.matteopinna.myroutines.feature.tasks.domain.Priority
import it.matteopinna.myroutines.feature.tasks.domain.Project
import it.matteopinna.myroutines.feature.tasks.domain.ProjectLinkKind
import it.matteopinna.myroutines.feature.tasks.domain.ProjectTemplateContent
import it.matteopinna.myroutines.feature.tasks.domain.ProjectTemplateStore
import it.matteopinna.myroutines.feature.tasks.domain.TaskDetails
import it.matteopinna.myroutines.feature.tasks.domain.TaskState
import it.matteopinna.myroutines.feature.tasks.domain.TaskTemplateContent
import it.matteopinna.myroutines.feature.tasks.domain.TemplateDates
import it.matteopinna.myroutines.feature.tasks.domain.TemplateKind
import it.matteopinna.myroutines.feature.tasks.domain.TemplateRepository
import it.matteopinna.myroutines.feature.tasks.domain.TemplateSummary
import it.matteopinna.myroutines.feature.tasks.domain.Tier
import it.matteopinna.myroutines.notifications.domain.ReminderRepository
import it.matteopinna.myroutines.notifications.domain.ReminderSpec
import it.matteopinna.myroutines.notifications.domain.ReminderTarget
import it.matteopinna.myroutines.notifications.domain.ReminderTargetType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlinx.datetime.LocalDate
import kotlin.time.Clock
import it.matteopinna.myroutines.database.Task as TaskRow

/** The collaborators a template needs to read and rebuild tasks and projects. */
class TemplateParts(
    val tasks: SqlTaskRepository,
    val projects: ProjectTemplateStore,
    val details: ProjectTemplateStore,
    val labels: SqlLabelRepository,
    val fields: SqlCustomFieldRepository,
    val recurrences: TaskRecurrences,
    val reminders: ReminderRepository,
    val copier: ReminderCopier,
)

/**
 * Templates copy what an item holds when it is saved; editing the item later does not change them, and items
 * made from a template keep no link to it (independent copies). Using a template is one transaction; reminders
 * follow in their own, as for the occurrences of a series.
 */
class SqlTemplateRepository(
    private val database: MyRoutinesDatabase,
    private val outbox: SyncOutbox,
    private val parts: TemplateParts,
    private val ids: IdGenerator,
    private val clock: Clock,
    private val zones: ZoneProvider,
    private val dispatchers: AppDispatchers,
) : TemplateRepository {
    private val templates = database.itemTemplateQueries

    override fun observe(kind: TemplateKind): Flow<List<ItemTemplate>> =
        templates.selectAll().asFlow().mapToList(dispatchers.io).map { rows ->
            rows.filter { it.kind == kind.name }.map { it.toDomain() }
        }

    override suspend fun createBlank(kind: TemplateKind, name: String, description: String): Outcome<String> {
        if (name.isBlank()) return blankName()
        return database.write(dispatchers) {
            val payload =
                when (kind) {
                    TemplateKind.TASK -> TemplatePayloads.encode(TaskBlueprint(title = name.trim()))
                    TemplateKind.PROJECT -> TemplatePayloads.encode(ProjectBlueprint())
                }
            insert(kind, name, description, payload)
        }
    }

    override suspend fun createTaskFromScratch(
        name: String,
        description: String,
        content: TaskTemplateContent,
    ): Outcome<String> {
        if (name.isBlank()) return blankName()
        if (content.title.isBlank()) {
            return Outcome.Failure(
                AppError.Validation(FIELD_TITLE, "Title is empty", AppError.Validation.Reason.MISSING_TEXT),
            )
        }
        if (content.estimateMinutes != null && content.estimateMinutes < 0) {
            return Outcome.Failure(
                AppError.Validation(
                    FIELD_ESTIMATE,
                    "Estimate cannot be negative",
                    AppError.Validation.Reason.OUT_OF_RANGE,
                ),
            )
        }
        if (listOfNotNull(content.dueOffsetDays, content.plannedOffsetDays).any { it < 0 }) {
            return Outcome.Failure(
                AppError.Validation(
                    FIELD_DATE_OFFSET,
                    "Date offset cannot be negative",
                    AppError.Validation.Reason.OUT_OF_RANGE,
                ),
            )
        }
        return database.write(dispatchers) {
            val blueprint =
                TaskBlueprint(
                    title = content.title.trim(),
                    notes = content.notes.trim(),
                    priority = content.priority.level,
                    fields = content.fields,
                    asap = content.asap,
                    tier = content.tier.name,
                    estimateMinutes = content.estimateMinutes,
                    context = content.context?.name,
                    energy = content.energy?.name,
                    dueOffset = content.dueOffsetDays,
                    hardDeadline = content.hardDeadline && content.dueOffsetDays != null,
                    plannedOffset = content.plannedOffsetDays,
                    checklist = content.checklist.map(String::trim).filter(String::isNotEmpty),
                    subtasks = content.subtasks.map(String::trim).filter(String::isNotEmpty),
                )
            insert(TemplateKind.TASK, name, description, TemplatePayloads.encode(blueprint))
        }
    }

    override suspend fun createProjectFromScratch(
        name: String,
        description: String,
        content: ProjectTemplateContent,
    ): Outcome<String> {
        if (name.isBlank()) return blankName()
        if (content.dueOffsetDays != null && content.dueOffsetDays < 0) {
            return Outcome.Failure(
                AppError.Validation(
                    FIELD_DATE_OFFSET,
                    "Date offset cannot be negative",
                    AppError.Validation.Reason.OUT_OF_RANGE,
                ),
            )
        }
        return database.write(dispatchers) {
            val blueprint =
                ProjectBlueprint(
                    objective = content.objective.trim(),
                    notes = content.notes.trim(),
                    priority = content.priority.level,
                    fields = content.fields,
                    dueOffset = content.dueOffsetDays,
                    milestones =
                        content.milestones
                            .map(String::trim)
                            .filter(String::isNotEmpty)
                            .map(::MilestoneBlueprint),
                    tasks =
                        content.taskTitles
                            .map(String::trim)
                            .filter(String::isNotEmpty)
                            .map(::TaskBlueprint),
                )
            insert(TemplateKind.PROJECT, name, description, TemplatePayloads.encode(blueprint))
        }
    }

    override suspend fun saveTask(taskId: String, name: String, description: String): Outcome<String> {
        if (name.isBlank()) return blankName()
        val reminders = remindersOf(taskId)
        return database.write(dispatchers) {
            val row = database.taskQueries.selectById(taskId).executeAsOne()
            val blueprint =
                blueprintOf(row, clock.today(zones.current()), reminders.getValue(taskId), milestones = emptyList())
            insert(TemplateKind.TASK, name, description, TemplatePayloads.encode(blueprint))
        }
    }

    override suspend fun saveProject(projectId: String, name: String, description: String): Outcome<String> {
        if (name.isBlank()) return blankName()
        val open =
            withContext(dispatchers.io) {
                database.taskQueries
                    .selectForProject(projectId)
                    .executeAsList()
                    .filter { isOpen(it) }
            }
        val reminders = remindersOf(*open.map { it.id }.toTypedArray())
        return database.write(dispatchers) {
            val project = database.projectQueries.selectById(projectId).executeAsOne()
            val anchor = project.start_date?.let(LocalDate::parse) ?: clock.today(zones.current())
            val milestones = database.projectMilestoneQueries.selectForProject(projectId).executeAsList()
            val milestoneIds = milestones.map { it.id }
            val blueprint =
                ProjectBlueprint(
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
                    tasks = open.map { blueprintOf(it, anchor, reminders.getValue(it.id), milestoneIds) },
                )
            insert(TemplateKind.PROJECT, name, description, TemplatePayloads.encode(blueprint))
        }
    }

    override suspend fun rename(id: String, name: String, description: String): Outcome<Unit> {
        if (name.isBlank()) return blankName()
        return database.write(dispatchers) {
            templates.rename(name = name.trim(), description = description.trim(), updatedAt = now(), id = id)
            record(id)
        }
    }

    override suspend fun delete(id: String): Outcome<Unit> =
        database.write(dispatchers) {
            templates.setDeleted(deletedAt = now(), updatedAt = now(), id = id)
            record(id)
        }

    override suspend fun createTask(templateId: String, projectId: String?): Outcome<String> {
        val created =
            database
                .write(dispatchers) {
                    val payload = templates.selectById(templateId).executeAsOne().payload
                    val blueprint =
                        TemplatePayloads.task(payload)
                            ?: throw ValidationException(
                                AppError.Validation(
                                    FIELD_TEMPLATE,
                                    "Unreadable template",
                                    AppError.Validation.Reason.INVALID,
                                ),
                            )
                    val project = (projectId ?: blueprint.projectId)?.takeIf(::projectExists)
                    buildTask(blueprint, project, milestoneId = null, anchor = clock.today(zones.current()))
                }.unwrapValidation()
        return created.afterReminders()
    }

    override suspend fun createProject(templateId: String, name: String, start: LocalDate): Outcome<String> {
        if (name.isBlank()) return blankName()
        val created =
            database
                .write(dispatchers) {
                    val template = templates.selectById(templateId).executeAsOne()
                    val blueprint =
                        TemplatePayloads.project(template.payload)
                            ?: throw ValidationException(
                                AppError.Validation(
                                    FIELD_TEMPLATE,
                                    "Unreadable template",
                                    AppError.Validation.Reason.INVALID,
                                ),
                            )
                    val now = now()
                    val projectId =
                        parts.projects.insertProject(
                            Project(
                                id = "",
                                name = name.trim(),
                                objective = blueprint.objective,
                                notes = blueprint.notes,
                                priority = Priority.fromLevel(blueprint.priority.toLong()),
                                startDate = start,
                                dueDate = TemplateDates.dateAt(blueprint.dueOffset, start),
                                categoryId = blueprint.categoryId?.takeIf(::categoryExists),
                                color = blueprint.color,
                            ),
                            now,
                            template = template.name,
                        )
                    parts.labels.linkProjectTags(projectId, blueprint.tagIds.toSet(), now)
                    blueprint.fields.forEach { (field, value) -> parts.fields.writeValue(field, projectId, value, now) }
                    val milestoneIds =
                        blueprint.milestones.map {
                            val due = TemplateDates.dateAt(it.dueOffset, start)
                            parts.details.insertMilestone(projectId, it.title, it.notes, due, now)
                        }
                    blueprint.links.forEach {
                        val kind = ProjectLinkKind.fromStorage(it.kind)
                        parts.details.insertLinkRow(projectId, kind, it.title, it.url, it.targetId, now)
                    }
                    val built =
                        blueprint.tasks.map { task ->
                            buildTask(task, projectId, task.milestone?.let(milestoneIds::getOrNull), anchor = start)
                        }
                    Built(projectId, built.flatMap { it.reminders }, built.flatMap { it.occurrences })
                }.unwrapValidation()
        return created.afterReminders()
    }

    /** Task, subtasks, checklist, tags, values and series, inside the transaction. */
    private fun buildTask(
        blueprint: TaskBlueprint,
        projectId: String?,
        milestoneId: String?,
        anchor: LocalDate,
    ): Built {
        val now = now()
        val taskId =
            parts.tasks.insertTask(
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
                ),
                parentId = null,
            )
        blueprint.checklist.filter { it.isNotBlank() }.forEach { parts.tasks.insertChecklistItem(taskId, it) }
        blueprint.subtasks.filter { it.isNotBlank() }.forEach {
            parts.tasks.insertTask(TaskDetails(title = it), taskId)
        }
        parts.labels.linkTaskTags(taskId, blueprint.tagIds.toSet(), now)
        blueprint.fields.forEach { (field, value) -> parts.fields.writeValue(field, taskId, value, now) }
        val occurrences =
            blueprint.rule
                ?.toRule()
                ?.let { rule ->
                    val row = database.taskQueries.selectById(taskId).executeAsOne()
                    val start = (row.due_date ?: row.planned_date)?.let(LocalDate::parse) ?: anchor
                    val valid = rule.validate(start) == null
                    if (valid) parts.recurrences.setRule(row, rule, clock.today(zones.current())) else emptyList()
                }.orEmpty()
        val specs = blueprint.reminders.mapNotNull { it.toSpec() }
        return Built(taskId, listOf(taskId to specs).filter { it.second.isNotEmpty() }, occurrences)
    }

    /** Reminders of the new tasks, then of the occurrences their series created. */
    private suspend fun Outcome<Built>.afterReminders(): Outcome<String> =
        map { built ->
            built.reminders.forEach { (taskId, specs) ->
                parts.reminders.replace(ReminderTarget(ReminderTargetType.TASK, taskId), specs)
            }
            built.occurrences.forEach { parts.copier.copy(it.templateId, it.id) }
            built.id
        }

    private fun blueprintOf(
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
            checklist =
                database.checklistItemQueries
                    .selectForTask(row.id)
                    .executeAsList()
                    .map { it.title },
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

    private suspend fun remindersOf(vararg taskIds: String): Map<String, List<ReminderSpec>> =
        taskIds.associateWith { parts.reminders.observe(ReminderTarget(ReminderTargetType.TASK, it)).first() }

    private fun insert(kind: TemplateKind, name: String, description: String, payload: String): String {
        val id = ids.newId()
        val now = now()
        templates.insert(
            id = id,
            kind = kind.name,
            name = name.trim(),
            description = description.trim(),
            payload = payload,
            payload_version = TemplatePayloads.VERSION,
            position = templates.maxPosition(kind.name).executeAsOne() + 1,
            created_at = now,
            updated_at = now,
        )
        record(id)
        return id
    }

    private fun isOpen(row: TaskRow): Boolean = TaskState.fromStorage(row.state).isOpen

    private fun projectExists(id: String) =
        database.projectQueries
            .selectById(id)
            .executeAsOneOrNull()
            ?.let { it.deleted_at == null } == true

    private fun categoryExists(id: String) =
        database.labelQueries
            .selectCategory(id)
            .executeAsOneOrNull()
            ?.let { it.deleted_at == null } == true

    private fun blankName(): Outcome.Failure =
        Outcome.Failure(
            AppError.Validation("name", "Name is empty", AppError.Validation.Reason.MISSING_TEXT),
        )

    private fun record(id: String) {
        val row = templates.selectById(id).executeAsOne()
        val operation = if (row.deleted_at == null) SyncOperation.UPSERT else SyncOperation.DELETE
        val payload = SyncPayloads.template(row)
        outbox.record(SyncPayloads.ITEM_TEMPLATE, id, row.version, operation, payload, SyncPayloads.VERSION)
    }

    private fun now(): Long = clock.now().toEpochMilliseconds()

    /** What a transaction built: the new item, reminders still to set and occurrences still to ring. */
    private class Built(
        val id: String,
        val reminders: List<Pair<String, List<ReminderSpec>>>,
        val occurrences: List<CreatedOccurrence>,
    )

    companion object {
        const val FIELD_TEMPLATE = "template"
        const val FIELD_TITLE = "title"
        const val FIELD_ESTIMATE = "estimate"
        const val FIELD_DATE_OFFSET = "dateOffset"
    }
}

private fun Item_template.toDomain(): ItemTemplate {
    val kind = TemplateKind.fromStorage(kind)
    val summary =
        when (kind) {
            TemplateKind.TASK -> TemplatePayloads.task(payload)?.summary()
            TemplateKind.PROJECT -> TemplatePayloads.project(payload)?.summary()
        }
    return ItemTemplate(id, kind, name, description, summary ?: TemplateSummary())
}
