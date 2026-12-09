package it.matteopinna.myroutines.feature.tasks.data

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import it.matteopinna.myroutines.core.coroutines.AppDispatchers
import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.core.id.IdGenerator
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import it.matteopinna.myroutines.database.Note_item
import it.matteopinna.myroutines.database.SyncOperation
import it.matteopinna.myroutines.database.SyncOutbox
import it.matteopinna.myroutines.database.write
import it.matteopinna.myroutines.feature.tasks.domain.Note
import it.matteopinna.myroutines.feature.tasks.domain.NoteKind
import it.matteopinna.myroutines.feature.tasks.domain.NoteRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlin.time.Clock
import kotlin.time.Instant

internal class SqlNoteRepository(
    private val database: MyRoutinesDatabase,
    private val outbox: SyncOutbox,
    private val ids: IdGenerator,
    private val clock: Clock,
    private val dispatchers: AppDispatchers,
) : NoteRepository {
    private val queries = database.noteItemQueries

    override fun observeAll(): Flow<List<Note>> =
        queries
            .selectAll()
            .asFlow()
            .mapToList(dispatchers.io)
            .map { rows -> rows.map { it.toDomain() } }

    override suspend fun create(kind: NoteKind, title: String, body: String, url: String): Outcome<String> =
        write {
            val id = ids.newId()
            val now = now()
            queries.insert(id, kind.name, title.trim(), body.trim(), url.trim(), null, now, now)
            record(queries.selectById(id).executeAsOne())
            id
        }

    override suspend fun update(note: Note): Outcome<Unit> =
        write {
            queries.update(note.kind.name, note.title.trim(), note.body.trim(), note.url.trim(), now(), note.id)
            record(queries.selectById(note.id).executeAsOne())
        }

    override suspend fun delete(id: String): Outcome<Unit> = setDeleted(id, now())

    override suspend fun restore(id: String): Outcome<Unit> = setDeleted(id, null)

    private suspend fun setDeleted(id: String, at: Long?): Outcome<Unit> =
        write {
            queries.setDeleted(deletedAt = at, updatedAt = now(), id = id)
            record(queries.selectById(id).executeAsOne())
        }

    private fun now() = clock.now().toEpochMilliseconds()

    private suspend fun <T> write(block: () -> T): Outcome<T> = database.write(dispatchers, block)

    private fun record(row: Note_item) = NotePayloads.record(outbox, row)
}

internal fun Note_item.toDomain() =
    Note(id, NoteKind.fromStorage(kind), title, body, url, Instant.fromEpochMilliseconds(created_at))

/** Versioned sync DTO (spec §15) of the notes. */
internal object NotePayloads {
    private const val ENTITY = "note_item"
    private const val VERSION = 1L
    private val json = Json { encodeDefaults = true }

    fun record(outbox: SyncOutbox, row: Note_item) =
        outbox.record(
            ENTITY,
            row.id,
            row.version,
            SyncOperation.UPSERT,
            json.encodeToString(
                NotePayload(
                    row.id,
                    row.kind,
                    row.title,
                    row.body,
                    row.url,
                    row.source_inbox_id,
                    row.created_at,
                    row.updated_at,
                    row.deleted_at,
                    row.version,
                ),
            ),
            VERSION,
        )
}

@Serializable
private data class NotePayload(
    val id: String,
    val kind: String,
    val title: String,
    val body: String,
    val url: String,
    val sourceInboxId: String?,
    val createdAt: Long,
    val updatedAt: Long,
    val deletedAt: Long?,
    val version: Long,
)
