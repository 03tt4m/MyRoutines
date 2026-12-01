package it.matteopinna.myroutines.feature.tasks.domain

import it.matteopinna.myroutines.core.error.Outcome
import kotlinx.coroutines.flow.Flow
import kotlinx.datetime.LocalDate
import kotlin.time.Instant

interface InboxRepository {
    fun observeOpen(): Flow<List<InboxItem>>

    /** Saves locally before anything else: capture must never wait for parsing or network. */
    suspend fun capture(rawText: String, source: InboxSource = InboxSource.QUICK_CAPTURE): Outcome<InboxItem>

    suspend fun updateText(id: String, rawText: String): Outcome<Unit>

    suspend fun delete(id: String): Outcome<Unit>

    suspend fun restore(id: String): Outcome<Unit>

    /** Puts a converted capture back into the Inbox (undo of a conversion). */
    suspend fun reopen(id: String): Outcome<Unit>
}

interface TaskRepository {
    /** Top-level tasks with progress from subtasks and checklist. */
    fun observeTopLevel(): Flow<List<Task>>

    fun observeTask(id: String): Flow<Task?>

    fun observeSubtasks(parentId: String): Flow<List<Task>>

    fun observeChecklist(taskId: String): Flow<List<ChecklistItem>>

    suspend fun create(details: TaskDetails, parentId: String? = null): Outcome<String>

    /** Turns an Inbox capture into a task and marks the capture processed, atomically. */
    suspend fun createFromInbox(inboxItemId: String, details: TaskDetails): Outcome<String>

    suspend fun updateDetails(id: String, details: TaskDetails): Outcome<Unit>

    /**
     * Moves a task under [parentId] (null makes it top-level). There is only one level of subtasks:
     * fails with a validation error (reason "cycle") if [parentId] is the task itself, one of its
     * descendants or a task that is already a subtask. Identity, history, checklist and ledger time
     * are unchanged.
     */
    suspend fun setParent(id: String, parentId: String?): Outcome<Unit>

    /**
     * Closing an occurrence of a series creates the next one; reopening it takes back the next one if
     * untouched. [reason] goes to the state history (a skip, a dependency bypassed).
     */
    suspend fun setState(id: String, state: TaskState, reason: String? = null): Outcome<Unit>

    /**
     * Completes the task and its open subtasks in one transaction, recording the state history of each.
     * Used when the parent-completion setting is "complete subtasks too".
     */
    suspend fun completeWithChildren(id: String): Outcome<Unit>

    suspend fun delete(id: String): Outcome<Unit>

    suspend fun restore(id: String): Outcome<Unit>

    suspend fun addChecklistItem(taskId: String, title: String): Outcome<Unit>

    suspend fun setChecklistItemDone(itemId: String, done: Boolean): Outcome<Unit>

    suspend fun renameChecklistItem(itemId: String, title: String): Outcome<Unit>

    suspend fun deleteChecklistItem(itemId: String): Outcome<Unit>

    /** Persists a new order after a drag or an up/down move. */
    suspend fun reorderChecklist(taskId: String, orderedIds: List<String>): Outcome<Unit>

    /** State transitions of a task, oldest first, with the optional reason (spec §3 States). */
    fun observeStateHistory(id: String): Flow<List<StateHistoryEntry>>
}

/** One state transition of a task, with the optional reason the user or the app gave. */
data class StateHistoryEntry(
    val fromState: TaskState?,
    val toState: TaskState,
    val changedAt: Instant,
    val reason: String?,
)

interface ProjectRepository {
    fun observeAll(): Flow<List<Project>>

    fun observe(id: String): Flow<Project?>

    /** Top-level tasks of the project, open first. */
    fun observeTasks(projectId: String): Flow<List<Task>>

    /** Ledger time of the project's tasks; [sinceMs] (epoch milliseconds) opens the "recent" window. */
    fun observeTime(projectId: String, sinceMs: Long): Flow<ProjectTime>

    /** Creates the project when its id is blank. Returns the id. */
    suspend fun save(project: Project): Outcome<String>

    /** Deletes the project; its tasks stay, without a project, and the projects inside it move up one level. */
    suspend fun delete(id: String): Outcome<Unit>

    /** Brings a deleted project back from the Trash; the links its deletion removed stay removed. */
    suspend fun restore(id: String): Outcome<Unit>
}

/** What a project holds besides its tasks (spec §3 Projects): milestones, links, Ledger, goals, analysis. */
interface ProjectDetailsRepository {
    fun observeMilestones(projectId: String): Flow<List<ProjectMilestone>>

    /** Creates the milestone when its id is blank. Returns the id. */
    suspend fun saveMilestone(milestone: ProjectMilestone): Outcome<String>

    suspend fun setReached(id: String, reached: Boolean): Outcome<Unit>

    /** Deletes the milestone; its tasks stay in the project, without a milestone. */
    suspend fun deleteMilestone(id: String): Outcome<Unit>

    fun observeLinks(projectId: String): Flow<List<ProjectLink>>

    /** Adds an address; [url] must already be normalized. */
    suspend fun addUrl(projectId: String, title: String, url: String): Outcome<String>

    suspend fun addRoutine(projectId: String, routineId: String): Outcome<String>

    suspend fun updateLink(id: String, title: String, url: String?): Outcome<Unit>

    suspend fun deleteLink(id: String): Outcome<Unit>

    /** Routines that can be linked, by title. */
    fun observeRoutines(): Flow<List<RoutineChoice>>

    /** Goals that count the project. */
    fun observeGoals(projectId: String): Flow<List<LinkedGoal>>

    /** The newest [limit] Ledger entries on the project. */
    fun observeEntries(projectId: String, limit: Long): Flow<List<ProjectEntry>>

    /** Start and milliseconds of the project's Ledger entries from [sinceMs] on. */
    fun observeEntryTimes(projectId: String, sinceMs: Long): Flow<List<Pair<Instant, Long>>>

    /** Changes, milestones and completed tasks, newest first. */
    fun observeHistory(projectId: String, limit: Int): Flow<List<ProjectHistoryItem>>
}

/** Custom fields of tasks and projects and their values (spec §3 Templates/custom fields). */
interface CustomFieldRepository {
    fun observeFields(scope: FieldScope): Flow<List<CustomField>>

    /** Creates the field when its id is blank. Returns the id. The kind of an existing field stays as it is. */
    suspend fun saveField(field: CustomField): Outcome<String>

    /** Moves a field up (-1) or down (+1) among those of its scope. */
    suspend fun moveField(id: String, offset: Int): Outcome<Unit>

    /** Deletes the field and its values. */
    suspend fun deleteField(id: String): Outcome<Unit>

    /** Stored values of a task or project: field id to value. */
    fun observeValues(entityId: String): Flow<Map<String, String>>

    /** Stored values of live top-level tasks, grouped by task id and then field id. */
    fun observeTaskValues(): Flow<Map<String, Map<String, String>>>

    /** Sets a value already in stored form ([FieldValues.normalize]); "" clears it. */
    suspend fun setValue(fieldId: String, entityId: String, value: String): Outcome<Unit>

    /** What LINK fields can point to. */
    fun observeLinkTargets(): Flow<List<LinkChoice>>
}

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

    /** A new task from the template; [projectId] overrides the template's project. Returns its id. */
    suspend fun createTask(templateId: String, projectId: String? = null): Outcome<String>

    /** A new project from the template, its dates counted from [start]. Returns its id. */
    suspend fun createProject(templateId: String, name: String, start: LocalDate): Outcome<String>
}

interface LabelRepository {
    fun observeCategories(): Flow<List<Label>>

    fun observeTags(): Flow<List<Label>>

    suspend fun saveCategory(label: Label): Outcome<String>

    /** Deletes the category; tasks and projects keep existing without it. */
    suspend fun deleteCategory(id: String): Outcome<Unit>

    /** Returns the existing tag with the same name (any case) instead of creating a copy. */
    suspend fun tagNamed(name: String): Outcome<String>

    suspend fun saveTag(label: Label): Outcome<String>

    suspend fun deleteTag(id: String): Outcome<Unit>

    suspend fun setTaskTags(taskId: String, tagIds: Set<String>): Outcome<Unit>

    suspend fun setProjectTags(projectId: String, tagIds: Set<String>): Outcome<Unit>
}

interface RecurrenceRepository {
    /** The rule of the series [taskId] belongs to, null when it does not repeat or the series was stopped. */
    fun observeRule(taskId: String): Flow<RecurrenceRule?>

    /** Makes the task repeat, or changes its rule. Only top-level tasks repeat. */
    suspend fun setRule(taskId: String, rule: RecurrenceRule): Outcome<Unit>

    /** Stops creating occurrences. Existing ones stay, with their history. */
    suspend fun stop(taskId: String): Outcome<Unit>

    /** Closes this occurrence as skipped, and the series moves on. */
    suspend fun skip(taskId: String): Outcome<Unit>
}

interface DependencyRepository {
    fun observe(taskId: String): Flow<TaskDependencies>

    /** The nested dependency tree of [taskId], or null when it uses the flat edges (ADR 0006). */
    fun observeTree(taskId: String): Flow<DependencyNode?>

    /** Replaces the nested tree of [taskId]; null clears it back to the flat edges. */
    suspend fun saveTree(taskId: String, node: DependencyNode?)

    /** Fails with a validation error on "cycle" when [prerequisiteId] already waits for [taskId]. */
    suspend fun add(taskId: String, prerequisiteId: String, kind: DependencyKind = DependencyKind.STRICT): Outcome<Unit>

    suspend fun setKind(dependencyId: String, kind: DependencyKind): Outcome<Unit>

    /** Sets how the task combines its strict prerequisites. */
    suspend fun setOperator(taskId: String, operator: DependencyOperator): Outcome<Unit>

    suspend fun remove(dependencyId: String): Outcome<Unit>
}

interface OverdueRepository {
    /** Open top-level tasks whose deadline is before [today]. */
    fun observeOverdue(today: LocalDate): Flow<List<Task>>

    /** Moves the deadlines to [day]; the first deadline of each task is kept as the original one. */
    suspend fun reschedule(ids: List<String>, day: LocalDate): Outcome<Unit>
}
