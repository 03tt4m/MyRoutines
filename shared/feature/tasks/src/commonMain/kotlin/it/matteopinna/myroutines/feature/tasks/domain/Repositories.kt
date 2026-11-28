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
     * Closing an occurrence of a series creates the next one; reopening it takes back the next one if
     * untouched. [reason] goes to the state history (a skip, a dependency bypassed).
     */
    suspend fun setState(id: String, state: TaskState, reason: String? = null): Outcome<Unit>

    suspend fun delete(id: String): Outcome<Unit>

    suspend fun restore(id: String): Outcome<Unit>

    suspend fun addChecklistItem(taskId: String, title: String): Outcome<Unit>

    suspend fun setChecklistItemDone(itemId: String, done: Boolean): Outcome<Unit>

    suspend fun renameChecklistItem(itemId: String, title: String): Outcome<Unit>

    suspend fun deleteChecklistItem(itemId: String): Outcome<Unit>

    /** Persists a new order after a drag or an up/down move. */
    suspend fun reorderChecklist(taskId: String, orderedIds: List<String>): Outcome<Unit>
}

interface ProjectRepository {
    fun observeAll(): Flow<List<Project>>

    fun observe(id: String): Flow<Project?>

    /** Top-level tasks of the project, open first. */
    fun observeTasks(projectId: String): Flow<List<Task>>

    /** Ledger time of the project's tasks; [sinceMs] (epoch milliseconds) opens the "recent" window. */
    fun observeTime(projectId: String, sinceMs: Long): Flow<ProjectTime>

    /** Creates the project when its id is blank. Returns the id. */
    suspend fun save(project: Project): Outcome<String>

    /** Deletes the project; its tasks stay, without a project. */
    suspend fun delete(id: String): Outcome<Unit>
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

    /** Fails with a validation error on "cycle" when [prerequisiteId] already waits for [taskId]. */
    suspend fun add(taskId: String, prerequisiteId: String, kind: DependencyKind = DependencyKind.STRICT): Outcome<Unit>

    suspend fun setKind(dependencyId: String, kind: DependencyKind): Outcome<Unit>

    suspend fun remove(dependencyId: String): Outcome<Unit>
}

interface OverdueRepository {
    /** Open top-level tasks whose deadline is before [today]. */
    fun observeOverdue(today: LocalDate): Flow<List<Task>>

    /** Moves the deadlines to [day]; the first deadline of each task is kept as the original one. */
    suspend fun reschedule(ids: List<String>, day: LocalDate): Outcome<Unit>
}
