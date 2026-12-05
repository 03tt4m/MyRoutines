package it.matteopinna.myroutines.database

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import app.cash.sqldelight.coroutines.mapToOneOrNull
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

    override suspend fun save(checklist: StandaloneChecklist): Outcome<String> =
        database.write(dispatchers) { put(checklist, now()) }

    override suspend fun saveItem(item: StandaloneChecklistItem): Outcome<String> =
        database.write(dispatchers) { putItem(item, now()) }

    override suspend fun setItemDone(itemId: String, done: Boolean): Outcome<Unit> =
        database.write(dispatchers) {
            items.setDone(done = if (done) 1 else 0, updated_at = now(), id = itemId)
            recordItem(itemId)
        }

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
                position = item.position.toLong(),
                created_at = now,
                updated_at = now,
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

/** Converts a database row to the domain model. */
private fun it.matteopinna.myroutines.database.Standalone_checklist.toDomain(): StandaloneChecklist =
    StandaloneChecklist(
        id = id,
        title = title,
        createdAt = created_at,
        updatedAt = updated_at,
        deletedAt = deleted_at,
        version = version,
    )

/** Converts a database row to the domain model. */
private fun it.matteopinna.myroutines.database.Standalone_checklist_item.toItemDomain(): StandaloneChecklistItem =
    StandaloneChecklistItem(
        id = id,
        checklistId = checklist_id,
        title = title,
        done = done != 0L,
        position = position.toInt(),
        createdAt = created_at,
        updatedAt = updated_at,
        deletedAt = deleted_at,
        version = version,
    )
