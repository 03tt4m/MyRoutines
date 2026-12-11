package it.matteopinna.myroutines.feature.tasks.domain

import it.matteopinna.myroutines.core.checklist.ChecklistPlace
import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.core.inbox.ConversionType
import it.matteopinna.myroutines.core.task.SeriesReach
import it.matteopinna.myroutines.core.task.TaskSeries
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

interface TaskRepository : TaskCriteriaRepository {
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

    /** When a completed task was really done: the day and, if said, the time (ADR 0046). */
    suspend fun recordDone(id: String, day: LocalDate, minute: Int?): Outcome<Unit>

    /**
     * Completes the task and its open subtasks in one transaction, recording the state history of each.
     * Used when the parent-completion setting is "complete subtasks too".
     */
    suspend fun completeWithChildren(id: String): Outcome<Unit>

    suspend fun delete(id: String): Outcome<Unit>

    suspend fun restore(id: String): Outcome<Unit>

    suspend fun addChecklistItem(
        taskId: String,
        title: String,
        parentId: String? = null,
        section: String = "",
    ): Outcome<Unit>

    suspend fun setChecklistItemDone(itemId: String, done: Boolean): Outcome<Unit>

    suspend fun renameChecklistItem(itemId: String, title: String): Outcome<Unit>

    suspend fun deleteChecklistItem(itemId: String): Outcome<Unit>

    /** Persists a new order after a drag or an up/down move. */
    suspend fun arrangeChecklist(taskId: String, places: List<ChecklistPlace>): Outcome<Unit>

    /** Removes every tick of the task checklist. */
    suspend fun resetChecklist(taskId: String): Outcome<Unit>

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
    /** The fields defined for all, as templates, lists and filters use them. */
    fun observeFields(scope: FieldScope): Flow<List<CustomField>>

    /** Those plus the ones belonging to a single task or project. */
    fun observeAllFields(scope: FieldScope): Flow<List<CustomField>> = observeFields(scope)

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

interface RecurrenceRepository : TaskSeries {
    /** The rule of the series [taskId] belongs to, null when it does not repeat or the series was stopped. */
    fun observeRule(taskId: String): Flow<RecurrenceRule?>

    /** Makes the task repeat, or changes its rule. Only top-level tasks repeat. */
    suspend fun setRule(taskId: String, rule: RecurrenceRule): Outcome<Unit>

    /** Stops creating occurrences. Existing ones stay, with their history. */
    suspend fun stop(taskId: String): Outcome<Unit>

    /** Takes this occurrence away: only it, it and the ones after, or every open one. */
    suspend fun delete(taskId: String, reach: SeriesReach): Outcome<Unit>

    /** Closes this occurrence as skipped, and the series moves on. */
    suspend fun skip(taskId: String): Outcome<Unit>

    /** True while the series was set up a moment ago: its first day is still being chosen. */
    suspend fun isNewSeries(taskId: String): Boolean

    /** Starts a new series again from the day the task has now; true when it did. */
    suspend fun restartIfNew(taskId: String): Outcome<Boolean>
}
