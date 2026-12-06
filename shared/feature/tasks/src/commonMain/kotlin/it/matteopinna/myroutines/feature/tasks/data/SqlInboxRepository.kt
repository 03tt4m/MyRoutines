package it.matteopinna.myroutines.feature.tasks.data

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import it.matteopinna.myroutines.core.coroutines.AppDispatchers
import it.matteopinna.myroutines.core.error.AppError
import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.core.id.IdGenerator
import it.matteopinna.myroutines.core.inbox.ConversionType
import it.matteopinna.myroutines.database.Inbox_item
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import it.matteopinna.myroutines.database.SyncOperation
import it.matteopinna.myroutines.database.SyncOutbox
import it.matteopinna.myroutines.database.write
import it.matteopinna.myroutines.feature.tasks.domain.InboxItem
import it.matteopinna.myroutines.feature.tasks.domain.InboxRepository
import it.matteopinna.myroutines.feature.tasks.domain.InboxSource
import it.matteopinna.myroutines.feature.tasks.domain.NoteContent
import it.matteopinna.myroutines.feature.tasks.domain.NoteKind
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlin.time.Clock
import kotlin.time.Instant

internal class SqlInboxRepository(
    private val database: MyRoutinesDatabase,
    private val outbox: SyncOutbox,
    private val ids: IdGenerator,
    private val clock: Clock,
    private val dispatchers: AppDispatchers,
) : InboxRepository {
    private val queries = database.inboxItemQueries

    override fun observeOpen(): Flow<List<InboxItem>> =
        queries.selectOpen().asFlow().mapToList(dispatchers.io).map { rows ->
            rows.map { InboxItem(it.id, it.raw_text, Instant.fromEpochMilliseconds(it.created_at)) }
        }

    override suspend fun capture(rawText: String, source: InboxSource): Outcome<InboxItem> {
        val text = rawText.trim()
        if (text.isEmpty()) {
            return Outcome.Failure(
                AppError.Validation("rawText", "Empty capture", AppError.Validation.Reason.MISSING_TEXT),
            )
        }
        val id = ids.newId()
        val now = clock.now()
        return writing {
            queries.insert(id, text, source.storedValue, now.toEpochMilliseconds(), now.toEpochMilliseconds())
            recordChange(id)
            InboxItem(id, text, now)
        }
    }

    override suspend fun updateText(id: String, rawText: String): Outcome<Unit> {
        val text = rawText.trim()
        if (text.isEmpty()) {
            return Outcome.Failure(
                AppError.Validation("rawText", "Empty capture", AppError.Validation.Reason.MISSING_TEXT),
            )
        }
        return writing {
            queries.updateText(rawText = text, updatedAt = clock.now().toEpochMilliseconds(), id = id)
            recordChange(id)
        }
    }

    override suspend fun delete(id: String): Outcome<Unit> = setDeleted(id, clock.now().toEpochMilliseconds())

    override suspend fun restore(id: String): Outcome<Unit> = setDeleted(id, null)

    override suspend fun reopen(id: String): Outcome<Unit> =
        writing {
            queries.reopen(updatedAt = clock.now().toEpochMilliseconds(), id = id)
            recordChange(id)
        }

    override suspend fun markConverted(id: String, type: ConversionType, convertedId: String): Outcome<Unit> =
        writing {
            val row = queries.selectById(id).executeAsOneOrNull() ?: return@writing
            if (row.processed_at != null) return@writing
            queries.markProcessed(
                processedAt = clock.now().toEpochMilliseconds(),
                convertedType = type.name,
                convertedId = convertedId,
                id = id,
            )
            recordChange(id)
        }

    override suspend fun convertToNote(id: String, kind: NoteKind): Outcome<String> =
        database.write(dispatchers) {
            val row =
                queries.selectById(id).executeAsOneOrNull()?.takeIf { it.processed_at == null && it.deleted_at == null }
                    ?: throw IllegalStateException("Inbox item $id is not open")
            val content = NoteContent.from(kind, row.raw_text)
            val noteId = ids.newId()
            val now = clock.now().toEpochMilliseconds()
            database.noteItemQueries.insert(noteId, kind.name, content.title, content.body, content.url, id, now, now)
            NotePayloads.record(outbox, database.noteItemQueries.selectById(noteId).executeAsOne())
            queries.markProcessed(processedAt = now, convertedType = kind.name, convertedId = noteId, id = id)
            recordChange(id)
            noteId
        }

    private suspend fun setDeleted(id: String, deletedAt: Long?): Outcome<Unit> =
        writing {
            queries.setDeleted(deletedAt = deletedAt, updatedAt = clock.now().toEpochMilliseconds(), id = id)
            recordChange(id)
        }

    private fun recordChange(id: String) {
        val row: Inbox_item = queries.selectById(id).executeAsOne()
        outbox.record(
            SyncPayloads.INBOX_ITEM,
            id,
            row.version,
            SyncOperation.UPSERT,
            SyncPayloads.inboxItem(row),
            SyncPayloads.VERSION,
        )
    }

    private suspend fun <T> writing(block: () -> T): Outcome<T> = database.write(dispatchers, block)
}
