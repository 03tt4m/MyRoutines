package it.matteopinna.myroutines.feature.tasks.domain

import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.core.inbox.ConversionType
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

    /** Keeps the capture as a note of [kind] and takes it out of the Inbox. Returns the id of the note. */
    suspend fun convertToNote(id: String, kind: NoteKind): Outcome<String>

    /** Marks an Inbox item as converted to [type] with the given created id. */
    suspend fun markConverted(id: String, type: ConversionType, convertedId: String): Outcome<Unit>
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

    /**
     * A new task like [taskId], with its dates moved so that the earliest one falls on [date]. Checklist and
     * subtasks start again as not done.
     */
    suspend fun duplicateTask(taskId: String, title: String, date: LocalDate): Outcome<String>

    /** A new project like [projectId] with its open tasks, all dates moved so that it starts on [start]. */
    suspend fun duplicateProject(projectId: String, name: String, start: LocalDate): Outcome<String>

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
