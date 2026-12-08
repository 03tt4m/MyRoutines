package it.matteopinna.myroutines.feature.tasks.domain

import it.matteopinna.myroutines.core.error.Outcome
import kotlinx.coroutines.flow.Flow
import kotlinx.datetime.LocalDate

/** Reusable task and project templates (spec §3 Templates/custom fields). */
interface TemplateRepository {
    fun observe(kind: TemplateKind): Flow<List<ItemTemplate>>

    /** Creates a minimal template without copying an existing task or project. */
    suspend fun createBlank(kind: TemplateKind, name: String, description: String = ""): Outcome<String>

    /** Creates a task template from content entered directly in the template editor. */
    suspend fun createTaskFromScratch(
        name: String,
        description: String = "",
        content: TaskTemplateContent,
    ): Outcome<String>

    /** Creates a project template with content entered directly in the template editor. */
    suspend fun createProjectFromScratch(
        name: String,
        description: String = "",
        content: ProjectTemplateContent,
    ): Outcome<String>

    /** Copies the task, with checklist, subtasks, recurrence, reminders, tags and custom values. */
    suspend fun saveTask(taskId: String, name: String, description: String = ""): Outcome<String>

    /** Copies the project, with milestones, links, tags, custom values and its open tasks. */
    suspend fun saveProject(projectId: String, name: String, description: String = ""): Outcome<String>

    suspend fun rename(id: String, name: String, description: String): Outcome<Unit>

    suspend fun delete(id: String): Outcome<Unit>

    /**
     * A new task like [taskId], with its dates moved so that the earliest one falls on [date]. Checklist and
     * subtasks start again as not done.
     */
    suspend fun duplicateTask(taskId: String, title: String, date: LocalDate): Outcome<String>

    /** A new project like [projectId] with its open tasks, all dates moved so that it starts on [start]. */
    suspend fun duplicateProject(projectId: String, name: String, start: LocalDate): Outcome<String>

    /**
     * A new task from the template; [projectId] overrides the template's project. A repeating one ends on
     * [repeatUntil], one week after its first day when not given. Returns its id.
     */
    suspend fun createTask(
        templateId: String,
        projectId: String? = null,
        repeatUntil: LocalDate? = null,
    ): Outcome<String>

    /** A new project from the template, its dates counted from [start]. Returns its id. */
    suspend fun createProject(
        templateId: String,
        name: String,
        start: LocalDate,
        repeatUntil: LocalDate? = null,
    ): Outcome<String>
}
