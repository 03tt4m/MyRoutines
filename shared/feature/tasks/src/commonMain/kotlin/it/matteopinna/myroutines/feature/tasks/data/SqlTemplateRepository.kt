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
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import it.matteopinna.myroutines.database.SyncOutbox
import it.matteopinna.myroutines.database.write
import it.matteopinna.myroutines.feature.tasks.domain.ItemTemplate
import it.matteopinna.myroutines.feature.tasks.domain.ProjectTemplateContent
import it.matteopinna.myroutines.feature.tasks.domain.TaskTemplateContent
import it.matteopinna.myroutines.feature.tasks.domain.TemplateKind
import it.matteopinna.myroutines.feature.tasks.domain.TemplateRepository
import it.matteopinna.myroutines.notifications.domain.ReminderTarget
import it.matteopinna.myroutines.notifications.domain.ReminderTargetType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlinx.datetime.LocalDate
import kotlin.time.Clock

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
    private val store = TemplateStore(database, outbox, ids, clock)
    private val capture = TemplateCapture(database, parts)
    private val taskBuilder = TemplateTaskBuilder(database, parts, clock, zones)
    private val projectBuilder = TemplateProjectBuilder(database, parts, clock, taskBuilder)
    private val templates = store.templates
    private val duplicator = ItemDuplicator(database, capture, taskBuilder, projectBuilder)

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
            store.insert(kind, name, description, payload)
        }
    }

    override suspend fun createTaskFromScratch(
        name: String,
        description: String,
        content: TaskTemplateContent,
    ): Outcome<String> {
        if (name.isBlank()) return blankName()
        content.problem()?.let { return it }
        return database.write(dispatchers) {
            store.insert(TemplateKind.TASK, name, description, TemplatePayloads.encode(content.toBlueprint()))
        }
    }

    override suspend fun createProjectFromScratch(
        name: String,
        description: String,
        content: ProjectTemplateContent,
    ): Outcome<String> {
        if (name.isBlank()) return blankName()
        content.problem()?.let { return it }
        return database.write(dispatchers) {
            store.insert(TemplateKind.PROJECT, name, description, TemplatePayloads.encode(content.toBlueprint()))
        }
    }

    override suspend fun saveTask(taskId: String, name: String, description: String): Outcome<String> {
        if (name.isBlank()) return blankName()
        val reminders = capture.remindersOf(taskId)
        return database.write(dispatchers) {
            val row = database.taskQueries.selectById(taskId).executeAsOne()
            val today = clock.today(zones.current())
            val blueprint = capture.task(row, today, reminders.getValue(taskId), milestones = emptyList())
            store.insert(TemplateKind.TASK, name, description, TemplatePayloads.encode(blueprint))
        }
    }

    override suspend fun saveProject(projectId: String, name: String, description: String): Outcome<String> {
        if (name.isBlank()) return blankName()
        val open = withContext(dispatchers.io) { capture.openTasksOf(projectId) }
        val reminders = capture.remindersOf(*open.map { it.id }.toTypedArray())
        return database.write(dispatchers) {
            val blueprint = capture.project(projectId, clock.today(zones.current()), open, reminders)
            store.insert(TemplateKind.PROJECT, name, description, TemplatePayloads.encode(blueprint))
        }
    }

    override suspend fun rename(id: String, name: String, description: String): Outcome<Unit> {
        if (name.isBlank()) return blankName()
        return database.write(dispatchers) { store.rename(id, name, description) }
    }

    override suspend fun delete(id: String): Outcome<Unit> = database.write(dispatchers) { store.delete(id) }

    override suspend fun duplicateTask(taskId: String, title: String, date: LocalDate): Outcome<String> {
        if (title.isBlank()) return blankName()
        val reminders = capture.remindersOf(taskId).getValue(taskId)
        return database
            .write(dispatchers) { duplicator.task(taskId, title, date, reminders) }
            .unwrapValidation()
            .afterReminders()
    }

    override suspend fun duplicateProject(projectId: String, name: String, start: LocalDate): Outcome<String> {
        if (name.isBlank()) return blankName()
        val open = withContext(dispatchers.io) { capture.openTasksOf(projectId) }
        val reminders = capture.remindersOf(*open.map { it.id }.toTypedArray())
        return database
            .write(dispatchers) { duplicator.project(projectId, name, start, open, reminders) }
            .unwrapValidation()
            .afterReminders()
    }

    override suspend fun createTask(templateId: String, projectId: String?, repeatUntil: LocalDate?): Outcome<String> {
        val created =
            database
                .write(dispatchers) {
                    val payload = templates.selectById(templateId).executeAsOne().payload
                    val blueprint = TemplatePayloads.task(payload) ?: unreadableTemplate()
                    val project = (projectId ?: blueprint.projectId)?.takeIf(taskBuilder::projectExists)
                    val today = clock.today(zones.current())
                    val window = RepeatWindow(repeatUntil)
                    taskBuilder.task(blueprint, project, null, today, templateId, window)
                }.unwrapValidation()
        return created.afterReminders()
    }

    override suspend fun createProject(
        templateId: String,
        name: String,
        start: LocalDate,
        repeatUntil: LocalDate?,
    ): Outcome<String> {
        if (name.isBlank()) return blankName()
        val created =
            database
                .write(dispatchers) {
                    val template = templates.selectById(templateId).executeAsOne()
                    val blueprint = TemplatePayloads.project(template.payload) ?: unreadableTemplate()
                    projectBuilder.build(blueprint, template.name, name, start, templateId, repeatUntil)
                }.unwrapValidation()
        return created.afterReminders()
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

    private fun unreadableTemplate(): Nothing =
        throw ValidationException(
            AppError.Validation(FIELD_TEMPLATE, "Unreadable template", AppError.Validation.Reason.INVALID),
        )

    private fun blankName(): Outcome.Failure =
        Outcome.Failure(
            AppError.Validation("name", "Name is empty", AppError.Validation.Reason.MISSING_TEXT),
        )

    companion object {
        const val FIELD_TEMPLATE = "template"
        const val FIELD_TITLE = "title"
        const val FIELD_ESTIMATE = "estimate"
        const val FIELD_DATE_OFFSET = "dateOffset"
    }
}
