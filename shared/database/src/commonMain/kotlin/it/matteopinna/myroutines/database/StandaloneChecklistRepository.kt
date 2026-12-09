package it.matteopinna.myroutines.database

import it.matteopinna.myroutines.core.checklist.ChecklistPlace
import it.matteopinna.myroutines.core.error.Outcome
import kotlinx.coroutines.flow.Flow
import kotlinx.datetime.LocalDate

/** A standalone checklist, independent of any task. */
data class StandaloneChecklist(
    val id: String,
    val title: String,
    val createdAt: Long,
    val updatedAt: Long,
    val deletedAt: Long?,
    val version: Long,
    /** Free label such as Studio or Casa; empty when none. */
    val context: String = "",
    val notes: String = "",
    val resetEvery: ChecklistReset = ChecklistReset.MANUAL,
    /** Epoch day of the last automatic reset (0 when never). */
    val lastResetDay: Long = 0,
)

/** When the ticks of a checklist are cleared by themselves. */
enum class ChecklistReset { MANUAL, DAILY, WEEKLY }

/** How many items a checklist has and how many are ticked. */
data class ChecklistProgress(
    val done: Int,
    val total: Int,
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
    val parentId: String? = null,
    val section: String = "",
)

/** CRUD for standalone checklists and their items. */
interface StandaloneChecklistRepository {
    fun observeAll(): Flow<List<StandaloneChecklist>>

    fun observe(id: String): Flow<StandaloneChecklist?>

    fun observeItems(checklistId: String): Flow<List<StandaloneChecklistItem>>

    /** Ticked and total items of every checklist, by checklist id; a checklist without items is missing. */
    fun observeProgress(): Flow<Map<String, ChecklistProgress>>

    /** Clears the ticks of checklists that reset every day or week and have not been reset in this period. */
    suspend fun resetDue(today: LocalDate): Outcome<Unit>

    suspend fun save(checklist: StandaloneChecklist): Outcome<String>

    /** Saves the title of an existing item, or appends a new one where its parent and section say. */
    suspend fun saveItem(item: StandaloneChecklistItem): Outcome<String>

    /** Ticking an item ticks everything under it; unticking touches only the item. */
    suspend fun setItemDone(itemId: String, done: Boolean): Outcome<Unit>

    /** Stores levels, sections and order as listed. */
    suspend fun arrange(checklistId: String, places: List<ChecklistPlace>): Outcome<Unit>

    /** Removes every tick. */
    suspend fun reset(checklistId: String): Outcome<Unit>

    suspend fun delete(checklistId: String): Outcome<Unit>

    suspend fun deleteItem(itemId: String): Outcome<Unit>
}
