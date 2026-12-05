package it.matteopinna.myroutines.feature.tasks.data

import it.matteopinna.myroutines.database.MyRoutinesDatabase
import it.matteopinna.myroutines.database.SyncOperation
import it.matteopinna.myroutines.database.SyncOutbox

/** Queues categories, tags and their links for sync. */
internal class LabelRecords(
    database: MyRoutinesDatabase,
    private val outbox: SyncOutbox,
) {
    private val labels = database.labelQueries

    fun category(id: String) {
        val row = labels.selectCategory(id).executeAsOne()
        val operation = if (row.deleted_at == null) SyncOperation.UPSERT else SyncOperation.DELETE
        outbox.record(
            SyncPayloads.CATEGORY,
            id,
            row.version,
            operation,
            SyncPayloads.category(row),
            SyncPayloads.VERSION,
        )
    }

    fun tag(id: String) {
        val row = labels.selectTag(id).executeAsOne()
        val operation = if (row.deleted_at == null) SyncOperation.UPSERT else SyncOperation.DELETE
        outbox.record(SyncPayloads.TAG, id, row.version, operation, SyncPayloads.tag(row), SyncPayloads.VERSION)
    }

    fun taskTag(id: String) {
        val row = labels.selectTaskTagLink(id).executeAsOne()
        val operation = if (row.deleted_at == null) SyncOperation.UPSERT else SyncOperation.DELETE
        outbox.record(
            SyncPayloads.TASK_TAG,
            id,
            row.version,
            operation,
            SyncPayloads.taskTag(row),
            SyncPayloads.VERSION,
        )
    }

    fun projectTag(id: String) {
        val row = labels.selectProjectTagLink(id).executeAsOne()
        val operation = if (row.deleted_at == null) SyncOperation.UPSERT else SyncOperation.DELETE
        outbox.record(
            SyncPayloads.PROJECT_TAG,
            id,
            row.version,
            operation,
            SyncPayloads.projectTag(row),
            SyncPayloads.VERSION,
        )
    }
}
