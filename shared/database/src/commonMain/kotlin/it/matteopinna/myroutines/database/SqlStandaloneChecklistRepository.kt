package it.matteopinna.myroutines.database

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import app.cash.sqldelight.coroutines.mapToOneOrNull
import it.matteopinna.myroutines.core.checklist.ChecklistPlace
import it.matteopinna.myroutines.core.checklist.ChecklistTree
import it.matteopinna.myroutines.core.coroutines.AppDispatchers
import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.core.id.IdGenerator
import it.matteopinna.myroutines.database.StandaloneChecklist
import it.matteopinna.myroutines.database.StandaloneChecklistItem
import it.matteopinna.myroutines.database.write
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import kotlin.time.Clock

private const val ENTITY = "standalone_checklist"
private const val ENTITY_ITEM = "standalone_checklist_item"

/** SQLDelight-backed implementation of [StandaloneChecklistRepository]. */
internal class SqlStandaloneChecklistRepository(
    private val database: MyRoutinesDatabase,
    private val outbox: SyncOutbox,
    private val ids: IdGenerator,
    private val dispatchers: AppDispatchers,
    private val clock: Clock,
) : StandaloneChecklistRepository {
    private val checklists = database.standaloneChecklistQueries
    private val items = database.standaloneChecklistItemQueries

    override fun observeAll(): Flow<List<StandaloneChecklist>> =
        checklists
            .selectAll()
            .asFlow()
            .mapToList(dispatchers.io)
            .map { rows -> rows.map { it.toDomain() } }

    override fun observe(id: String): Flow<StandaloneChecklist?> =
        checklists.selectById(id).asFlow().mapToOneOrNull(dispatchers.io).map { row ->
            row
                ?.takeIf {
                    it.deleted_at ==
                        null
                }?.toDomain()
        }

    override fun observeItems(checklistId: String): Flow<List<StandaloneChecklistItem>> =
        items.selectForChecklist(checklistId).asFlow().mapToList(dispatchers.io).map { rows ->
            rows.map { it.toItemDomain() }
        }

    override fun observeProgress(): Flow<Map<String, ChecklistProgress>> =
        items.progress().asFlow().mapToList(dispatchers.io).map { rows ->
            rows.associate { it.checklist_id to ChecklistProgress(done = it.done.toInt(), total = it.total.toInt()) }
        }

    override suspend fun resetDue(today: LocalDate): Outcome<Unit> =
        database.write(dispatchers) {
            val periodStart = { reset: ChecklistReset -> periodStartDay(today, reset) }
            checklists.selectAll().executeAsList().map { it.toDomain() }.forEach { list ->
                if (list.resetEvery == ChecklistReset.MANUAL ||
                    list.lastResetDay >= periodStart(list.resetEvery)
                ) {
                    return@forEach
                }
                items
                    .selectForChecklist(
                        list.id,
                    ).executeAsList()
                    .filter { it.done != 0L }
                    .forEach { tick(it.id, false) }
                checklists.setLastReset(day = today.toEpochDays(), updatedAt = now(), id = list.id)
                record(list.id)
            }
        }

    override suspend fun save(checklist: StandaloneChecklist): Outcome<String> =
        database.write(dispatchers) { put(checklist, now()) }

    override suspend fun saveItem(item: StandaloneChecklistItem): Outcome<String> =
        database.write(dispatchers) { putItem(item, now()) }

    override suspend fun setItemDone(itemId: String, done: Boolean): Outcome<Unit> =
        database.write(dispatchers) {
            val owner = items.selectById(itemId).executeAsOne().checklist_id
            val under = if (done) tree(owner).descendants(itemId) else emptyList()
            (listOf(itemId) + under).forEach { id -> tick(id, done) }
        }

    override suspend fun arrange(checklistId: String, places: List<ChecklistPlace>): Outcome<Unit> =
        database.write(dispatchers) {
            val rows = items.selectForChecklist(checklistId).executeAsList().associateBy { it.id }
            places.forEachIndexed { index, place ->
                val row = rows[place.id] ?: return@forEachIndexed
                val position = index + 1L
                val same =
                    row.position == position && row.parent_id == place.parentId && row.section == place.section
                if (!same) {
                    items.place(position, place.parentId, place.section, now(), place.id)
                    recordItem(place.id)
                }
            }
        }

    override suspend fun reset(checklistId: String): Outcome<Unit> =
        database.write(dispatchers) {
            items.selectForChecklist(checklistId).executeAsList().filter { it.done != 0L }.forEach {
                tick(it.id, false)
            }
        }

    private fun tick(id: String, done: Boolean) {
        items.setDone(done = if (done) 1 else 0, updated_at = now(), id = id)
        recordItem(id)
    }

    private fun tree(checklistId: String): ChecklistTree =
        ChecklistTree(
            items.selectForChecklist(checklistId).executeAsList().map {
                ChecklistPlace(it.id, it.parent_id, it.section)
            },
        )

    override suspend fun delete(checklistId: String): Outcome<Unit> =
        database.write(dispatchers) {
            val now = now()
            items.selectForChecklist(checklistId).executeAsList().forEach { row ->
                items.setDeleted(deletedAt = now, updatedAt = now, id = row.id)
                recordItem(row.id)
            }
            checklists.setDeleted(deletedAt = now, updatedAt = now, id = checklistId)
            record(checklistId)
        }

    override suspend fun deleteItem(itemId: String): Outcome<Unit> =
        database.write(dispatchers) {
            val row = items.selectById(itemId).executeAsOne()
            // The sub-items stay, one level up.
            items.selectForChecklist(row.checklist_id).executeAsList().filter { it.parent_id == itemId }.forEach {
                items.place(it.position, row.parent_id, it.section, now(), it.id)
                recordItem(it.id)
            }
            items.setDeleted(deletedAt = now(), updatedAt = now(), id = itemId)
            recordItem(itemId)
        }

    private fun put(checklist: StandaloneChecklist, now: Long): String {
        val existing = checklist.id.takeIf { it.isNotBlank() }?.let { checklists.selectById(it).executeAsOneOrNull() }
        val id = existing?.id ?: ids.newId()
        if (existing == null) {
            checklists.insert(id = id, title = checklist.title, created_at = now, updated_at = now)
        } else {
            checklists.update(title = checklist.title, updated_at = now, id = id)
        }
        // Written in the same transaction, before the row is queued, so the version stays the one just bumped.
        checklists.setDetails(
            context = checklist.context,
            notes = checklist.notes,
            resetEvery = checklist.resetEvery.name,
            id = id,
        )
        record(id)
        return id
    }

    private fun putItem(item: StandaloneChecklistItem, now: Long): String {
        val existing = item.id.takeIf { it.isNotBlank() }?.let { items.selectById(it).executeAsOneOrNull() }
        val id = existing?.id ?: ids.newId()
        if (existing == null) {
            items.insert(
                id = id,
                checklist_id = item.checklistId,
                title = item.title,
                position =
                    item.position.toLong().takeIf { it > 0 }
                        ?: (items.maxPosition(item.checklistId).executeAsOne() + 1),
                created_at = now,
                updated_at = now,
                parent_id = item.parentId,
                section = item.section,
            )
        } else {
            items.update(title = item.title, updated_at = now, id = id)
        }
        recordItem(id)
        return id
    }

    private fun record(id: String) {
        val row = checklists.selectById(id).executeAsOne()
        outbox.record(ENTITY, row.id, row.version, SyncOperation.UPSERT, "", 1L)
    }

    private fun recordItem(id: String) {
        val row = items.selectById(id).executeAsOne()
        outbox.record(ENTITY_ITEM, row.id, row.version, SyncOperation.UPSERT, "", 1L)
    }

    private fun now(): Long = clock.now().toEpochMilliseconds()
}

/** Factory: creates a [StandaloneChecklistRepository] backed by SQLDelight. */
fun standaloneChecklistRepository(
    database: MyRoutinesDatabase,
    outbox: SyncOutbox,
    ids: IdGenerator,
    dispatchers: AppDispatchers,
    clock: Clock,
): StandaloneChecklistRepository =
    SqlStandaloneChecklistRepository(database, outbox, ids, dispatchers, clock)

/** First day of the period [today] belongs to: today itself, or the Monday of its week. */
internal fun periodStartDay(today: LocalDate, reset: ChecklistReset): Long =
    when (reset) {
        ChecklistReset.WEEKLY -> today.toEpochDays() - (today.dayOfWeek.ordinal)
        else -> today.toEpochDays()
    }
