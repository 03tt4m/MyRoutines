package it.matteopinna.myroutines.feature.tasks.data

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

    suspend fun add(taskId: String, title: String): Outcome<Unit> {
        val text = title.trim()
        if (text.isEmpty()) return emptyItem()
        return writing { append(taskId, text) }
    }

    /** Appends an item inside the caller's transaction. */
    fun append(taskId: String, title: String) {
        val id = ids.newId()
        val position = checklist.maxPosition(taskId).executeAsOne() + 1
        checklist.insert(id, taskId, title.trim(), position, now(), now())
        record(id)
    }

    suspend fun setDone(itemId: String, done: Boolean): Outcome<Unit> =
        writing {
            checklist.setDone(done = done.toLong(), updatedAt = now(), id = itemId)
            record(itemId)
        }

    suspend fun rename(itemId: String, title: String): Outcome<Unit> {
        val text = title.trim()
        if (text.isEmpty()) return emptyItem()
        return writing {
            checklist.rename(title = text, updatedAt = now(), id = itemId)
            record(itemId)
        }
    }

    suspend fun delete(itemId: String): Outcome<Unit> =
        writing {
            checklist.setDeleted(deletedAt = now(), updatedAt = now(), id = itemId)
            record(itemId)
        }

    suspend fun reorder(taskId: String, orderedIds: List<String>): Outcome<Unit> =
        writing {
            orderedIds.forEachIndexed { index, itemId ->
                checklist.setPosition(position = index.toLong() + 1, updatedAt = now(), id = itemId)
                record(itemId)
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
