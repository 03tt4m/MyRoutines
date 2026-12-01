package it.matteopinna.myroutines.database

import it.matteopinna.myroutines.core.error.Outcome
import kotlinx.coroutines.flow.Flow

/** A standalone checklist, independent of any task. */
data class StandaloneChecklist(
    val id: String,
    val title: String,
    val createdAt: Long,
    val updatedAt: Long,
    val deletedAt: Long?,
    val version: Long,
)

/** One item of a standalone checklist. */
data class StandaloneChecklistItem(
    val id: String,
    val checklistId: String,
    val title: String,
    val done: Boolean,
    val position: Int,
    val createdAt: Long,
    val updatedAt: Long,
    val deletedAt: Long?,
    val version: Long,
)

/** CRUD for standalone checklists and their items. */
interface StandaloneChecklistRepository {
    fun observeAll(): Flow<List<StandaloneChecklist>>

    fun observe(id: String): Flow<StandaloneChecklist?>

    fun observeItems(checklistId: String): Flow<List<StandaloneChecklistItem>>

    suspend fun save(checklist: StandaloneChecklist): Outcome<String>

    suspend fun saveItem(item: StandaloneChecklistItem): Outcome<String>

    suspend fun setItemDone(itemId: String, done: Boolean): Outcome<Unit>

    suspend fun delete(checklistId: String): Outcome<Unit>

    suspend fun deleteItem(itemId: String): Outcome<Unit>
}
