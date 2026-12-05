package it.matteopinna.myroutines.feature.tasks.data

import it.matteopinna.myroutines.core.id.IdGenerator
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import it.matteopinna.myroutines.database.SyncOperation
import it.matteopinna.myroutines.database.SyncOutbox
import it.matteopinna.myroutines.feature.tasks.domain.TemplateKind
import kotlin.time.Clock

/** The template rows and their sync records. Writes run inside the caller's transaction. */
internal class TemplateStore(
    database: MyRoutinesDatabase,
    private val outbox: SyncOutbox,
    private val ids: IdGenerator,
    private val clock: Clock,
) {
    val templates = database.itemTemplateQueries

    fun insert(kind: TemplateKind, name: String, description: String, payload: String): String {
        val id = ids.newId()
        val now = now()
        templates.insert(
            id = id,
            kind = kind.name,
            name = name.trim(),
            description = description.trim(),
            payload = payload,
            payload_version = TemplatePayloads.VERSION,
            position = templates.maxPosition(kind.name).executeAsOne() + 1,
            created_at = now,
            updated_at = now,
        )
        record(id)
        return id
    }

    fun rename(id: String, name: String, description: String) {
        templates.rename(name = name.trim(), description = description.trim(), updatedAt = now(), id = id)
        record(id)
    }

    fun delete(id: String) {
        templates.setDeleted(deletedAt = now(), updatedAt = now(), id = id)
        record(id)
    }

    private fun record(id: String) {
        val row = templates.selectById(id).executeAsOne()
        val operation = if (row.deleted_at == null) SyncOperation.UPSERT else SyncOperation.DELETE
        val payload = SyncPayloads.template(row)
        outbox.record(SyncPayloads.ITEM_TEMPLATE, id, row.version, operation, payload, SyncPayloads.VERSION)
    }

    private fun now(): Long = clock.now().toEpochMilliseconds()
}
