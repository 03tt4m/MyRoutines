package it.matteopinna.myroutines.database

import it.matteopinna.myroutines.core.id.IdGenerator

private const val ENTITY = "standalone_checklist"
private const val ENTITY_ITEM = "standalone_checklist_item"

/** Row writes of the standalone checklists; each one queues its row in the outbox. */
internal class StandaloneChecklistWrites(
    database: MyRoutinesDatabase,
    private val outbox: SyncOutbox,
    private val ids: IdGenerator,
) {
    private val checklists = database.standaloneChecklistQueries
    private val items = database.standaloneChecklistItemQueries

    fun put(checklist: StandaloneChecklist, now: Long): String {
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

    fun putItem(item: StandaloneChecklistItem, now: Long): String {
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

    fun record(id: String) {
        val row = checklists.selectById(id).executeAsOne()
        outbox.record(ENTITY, row.id, row.version, SyncOperation.UPSERT, "", 1L)
    }

    fun recordItem(id: String) {
        val row = items.selectById(id).executeAsOne()
        outbox.record(ENTITY_ITEM, row.id, row.version, SyncOperation.UPSERT, "", 1L)
    }
}
