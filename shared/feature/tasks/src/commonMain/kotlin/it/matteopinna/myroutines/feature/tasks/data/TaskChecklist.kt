package it.matteopinna.myroutines.feature.tasks.data

import it.matteopinna.myroutines.core.checklist.ChecklistPlace
import it.matteopinna.myroutines.core.checklist.ChecklistTree
import it.matteopinna.myroutines.core.coroutines.AppDispatchers
import it.matteopinna.myroutines.core.error.AppError
import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.core.id.IdGenerator
import it.matteopinna.myroutines.database.Checklist_item
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import it.matteopinna.myroutines.database.SyncOperation
import it.matteopinna.myroutines.database.SyncOutbox
import it.matteopinna.myroutines.database.toLong
import it.matteopinna.myroutines.database.write
import kotlin.time.Clock

/** The checklist of a task: items are added, renamed, ticked, ordered and removed. */
internal class TaskChecklist(
    private val database: MyRoutinesDatabase,
    private val outbox: SyncOutbox,
    private val ids: IdGenerator,
    private val clock: Clock,
    private val dispatchers: AppDispatchers,
) {
    private val checklist = database.checklistItemQueries

    suspend fun add(
        taskId: String,
        title: String,
        parentId: String?,
        section: String,
    ): Outcome<Unit> {
        val text = title.trim()
        if (text.isEmpty()) return emptyItem()
        return writing { append(taskId, text, parentId, section.trim()) }
    }

    /** Appends an item inside the caller's transaction and returns its id. */
    fun append(
        taskId: String,
        title: String,
        parentId: String? = null,
        section: String = "",
    ): String {
        val id = ids.newId()
        val position = checklist.maxPosition(taskId).executeAsOne() + 1
        checklist.insert(id, taskId, title.trim(), position, now(), now(), parentId, section)
        record(id)
        return id
    }

    /** Ticking an item ticks everything under it; unticking touches only the item. */
    suspend fun setDone(itemId: String, done: Boolean): Outcome<Unit> =
        writing {
            val taskId = checklist.selectById(itemId).executeAsOne().task_id
            val under = if (done) tree(taskId).descendants(itemId) else emptyList()
            (listOf(itemId) + under).forEach { tick(it, done) }
        }

    suspend fun reset(taskId: String): Outcome<Unit> =
        writing {
            checklist
                .selectForTask(taskId)
                .executeAsList()
                .filter { it.done != 0L }
                .forEach { tick(it.id, false) }
        }

    private fun tick(id: String, done: Boolean) {
        checklist.setDone(done = done.toLong(), updatedAt = now(), id = id)
        record(id)
    }

    private fun tree(taskId: String): ChecklistTree =
        ChecklistTree(
            checklist.selectForTask(taskId).executeAsList().map { ChecklistPlace(it.id, it.parent_id, it.section) },
        )

    suspend fun rename(itemId: String, title: String): Outcome<Unit> {
        val text = title.trim()
        if (text.isEmpty()) return emptyItem()
        return writing {
            checklist.rename(title = text, updatedAt = now(), id = itemId)
            record(itemId)
        }
    }

    /** The sub-items of a removed item stay, one level up. */
    suspend fun delete(itemId: String): Outcome<Unit> =
        writing {
            val row = checklist.selectById(itemId).executeAsOne()
            checklist.selectForTask(row.task_id).executeAsList().filter { it.parent_id == itemId }.forEach {
                checklist.place(it.position, row.parent_id, it.section, now(), it.id)
                record(it.id)
            }
            checklist.setDeleted(deletedAt = now(), updatedAt = now(), id = itemId)
            record(itemId)
        }

    suspend fun arrange(taskId: String, places: List<ChecklistPlace>): Outcome<Unit> =
        writing {
            val rows = checklist.selectForTask(taskId).executeAsList().associateBy { it.id }
            places.forEachIndexed { index, place ->
                val row = rows[place.id] ?: return@forEachIndexed
                val position = index + 1L
                val same =
                    row.position == position && row.parent_id == place.parentId && row.section == place.section
                if (!same) {
                    checklist.place(position, place.parentId, place.section, now(), place.id)
                    record(place.id)
                }
            }
        }

    private fun record(id: String) {
        val row: Checklist_item = checklist.selectById(id).executeAsOne()
        val operation = if (row.deleted_at == null) SyncOperation.UPSERT else SyncOperation.DELETE
        outbox.record(
            SyncPayloads.CHECKLIST_ITEM,
            id,
            row.version,
            operation,
            SyncPayloads.checklistItem(row),
            SyncPayloads.VERSION,
        )
    }

    private fun emptyItem(): Outcome.Failure =
        Outcome.Failure(
            AppError.Validation("title", "Empty checklist item", AppError.Validation.Reason.MISSING_TEXT),
        )

    private fun now(): Long = clock.now().toEpochMilliseconds()

    private suspend fun <T> writing(block: () -> T): Outcome<T> = database.write(dispatchers, block)
}
