package it.matteopinna.myroutines.feature.tasks.data

import it.matteopinna.myroutines.core.coroutines.AppDispatchers
import it.matteopinna.myroutines.core.error.AppError
import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.core.id.IdGenerator
import it.matteopinna.myroutines.core.rule.EmptyRuleContextProvider
import it.matteopinna.myroutines.core.rule.RuleContextProvider
import it.matteopinna.myroutines.core.time.ZoneProvider
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import it.matteopinna.myroutines.database.SyncOutbox
import it.matteopinna.myroutines.database.write
import it.matteopinna.myroutines.feature.tasks.domain.ChecklistItem
import it.matteopinna.myroutines.feature.tasks.domain.StateHistoryEntry
import it.matteopinna.myroutines.feature.tasks.domain.Task
import it.matteopinna.myroutines.feature.tasks.domain.TaskDetails
import it.matteopinna.myroutines.feature.tasks.domain.TaskRepository
import it.matteopinna.myroutines.feature.tasks.domain.TaskState
import kotlinx.coroutines.flow.Flow
import kotlin.time.Clock

class SqlTaskRepository(
    private val database: MyRoutinesDatabase,
    private val outbox: SyncOutbox,
    private val ids: IdGenerator,
    private val clock: Clock,
    private val zones: ZoneProvider,
    private val dispatchers: AppDispatchers,
    private val recurrences: TaskRecurrences,
    private val reminders: ReminderCopier,
    private val fieldValues: TaskFieldValuesProvider? = null,
    private val signals: RuleContextProvider = EmptyRuleContextProvider,
) : TaskRepository {
    private val tasks = database.taskQueries

    /** Reads a custom field value of a task, or null when no provider is wired. */
    private val fields: (String, String) -> String? =
        fieldValues?.let { provider -> { id, fieldId -> provider.get(id, fieldId) } } ?: { _, _ -> null }

    private val streams =
        TaskStreams(database, dispatchers, PrerequisiteStreams(database, dispatchers, fields, signals))
    private val writer = TaskWriter(database, outbox, ids, clock, zones)
    private val checklist = TaskChecklist(database, outbox, ids, clock, dispatchers)
    private val lifecycle =
        TaskLifecycle(database, outbox, clock, zones, dispatchers, recurrences, reminders, writer)

    override fun observeTopLevel(): Flow<List<Task>> = streams.observeTopLevel()

    override fun observeTask(id: String): Flow<Task?> = streams.observeTask(id)

    override fun observeSubtasks(parentId: String): Flow<List<Task>> = streams.observeSubtasks(parentId)

    /** Used by projects: same mapping as every other task list. */
    fun observeForProject(projectId: String): Flow<List<Task>> = streams.observeForProject(projectId)

    override fun observeChecklist(taskId: String): Flow<List<ChecklistItem>> = streams.observeChecklist(taskId)

    override fun observeStateHistory(id: String): Flow<List<StateHistoryEntry>> = streams.observeStateHistory(id)

    override suspend fun create(details: TaskDetails, parentId: String?): Outcome<String> {
        validateTaskDetails(details)?.let { return it }
        return writing { insertTask(details, parentId) }
    }

    override suspend fun createFromInbox(inboxItemId: String, details: TaskDetails): Outcome<String> {
        validateTaskDetails(details)?.let { return it }
        return writing {
            val id = insertTask(details, parentId = null, sourceInboxId = inboxItemId)
            writer.markConverted(inboxItemId, id)
            id
        }
    }

    override suspend fun updateDetails(id: String, details: TaskDetails): Outcome<Unit> {
        val stored = tasks.selectById(id).executeAsOneOrNull()
        validateTaskDetails(details, stored)?.let { return it }
        return writing {
            val current = tasks.selectById(id).executeAsOneOrNull() ?: return@writing
            writer.update(current, details)
        }
    }

    @Suppress("ReturnCount") // Each way a move is refused or ignored.
    override suspend fun setParent(id: String, parentId: String?): Outcome<Unit> {
        // A task cannot be its own parent, and there is only one level of subtasks.
        if (parentId == id) return cycleFailure()
        val current = tasks.selectById(id).executeAsOneOrNull() ?: return Outcome.Success(Unit)
        if (current.deleted_at != null) return Outcome.Success(Unit)
        // The new parent must exist, be open and not already a subtask (one level only).
        if (parentId != null) {
            val parent = tasks.selectById(parentId).executeAsOneOrNull()
            if (parent == null || parent.deleted_at != null) return Outcome.Success(Unit)
            if (parent.parent_id != null) return cycleFailure()
            // A parent cannot be a descendant of the task: walk up from the parent to the root.
            var cursor: String? = parentId
            while (cursor != null) {
                if (cursor == id) return cycleFailure()
                cursor = tasks.selectById(cursor).executeAsOneOrNull()?.parent_id
            }
        }
        return writing {
            tasks.setParent(parentId = parentId, updatedAt = now(), id = id)
            recordTask(id)
        }
    }

    private fun cycleFailure(): Outcome.Failure =
        Outcome.Failure(
            AppError.Validation(
                "parentId",
                "Cannot move a task under itself or a descendant",
                AppError.Validation.Reason.CYCLE,
            ),
        )

    override suspend fun setState(id: String, state: TaskState, reason: String?): Outcome<Unit> =
        lifecycle.setState(id, state, reason)

    override suspend fun completeWithChildren(id: String): Outcome<Unit> = lifecycle.completeWithChildren(id)

    override suspend fun delete(id: String): Outcome<Unit> = lifecycle.setDeleted(id, deleted = true)

    override suspend fun restore(id: String): Outcome<Unit> = lifecycle.setDeleted(id, deleted = false)

    override suspend fun addChecklistItem(taskId: String, title: String): Outcome<Unit> = checklist.add(taskId, title)

    override suspend fun setChecklistItemDone(itemId: String, done: Boolean): Outcome<Unit> =
        checklist.setDone(itemId, done)

    override suspend fun renameChecklistItem(itemId: String, title: String): Outcome<Unit> =
        checklist.rename(itemId, title)

    override suspend fun deleteChecklistItem(itemId: String): Outcome<Unit> = checklist.delete(itemId)

    override suspend fun reorderChecklist(taskId: String, orderedIds: List<String>): Outcome<Unit> =
        checklist.reorder(taskId, orderedIds)

    /** Appends a checklist item inside the caller's transaction (templates use it). */
    internal fun insertChecklistItem(taskId: String, title: String) = checklist.append(taskId, title)

    /** Creates a task inside the caller's transaction; templates build on it. */
    internal fun insertTask(details: TaskDetails, parentId: String?, sourceInboxId: String? = null): String =
        writer.insert(details, parentId, sourceInboxId)

    fun recordTask(id: String) = writer.record(id)

    private fun now(): Long = clock.now().toEpochMilliseconds()

    private suspend fun <T> writing(block: () -> T): Outcome<T> = database.write(dispatchers, block)
}
