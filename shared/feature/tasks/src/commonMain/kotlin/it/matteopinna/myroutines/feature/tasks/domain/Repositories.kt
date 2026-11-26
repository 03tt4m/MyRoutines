package it.matteopinna.myroutines.feature.tasks.domain

import it.matteopinna.myroutines.core.error.Outcome
import kotlinx.coroutines.flow.Flow

interface InboxRepository {
    fun observeOpen(): Flow<List<InboxItem>>

    /** Saves locally before anything else: capture must never wait for parsing or network. */
    suspend fun capture(rawText: String): Outcome<InboxItem>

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

    suspend fun setState(id: String, state: TaskState): Outcome<Unit>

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

    /** Creates the project when its id is blank. Returns the id. */
    suspend fun save(project: Project): Outcome<String>

    /** Deletes the project; its tasks stay, without a project. */
    suspend fun delete(id: String): Outcome<Unit>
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
