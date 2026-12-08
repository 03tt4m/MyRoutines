package it.matteopinna.myroutines.database.trash

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import app.cash.sqldelight.db.SqlDriver
import it.matteopinna.myroutines.core.coroutines.AppDispatchers
import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import it.matteopinna.myroutines.database.SyncOperation
import it.matteopinna.myroutines.database.SyncOutbox
import it.matteopinna.myroutines.database.backup.SqliteTables
import it.matteopinna.myroutines.database.write
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlin.time.Clock

/** What a Trash entry is; [table] is where its row lives. */
enum class TrashKind(
    val table: String,
) {
    TASK("task"),
    PROJECT("project"),
    EVENT("calendar_event"),
    ROUTINE("routine"),
    GOAL("goal"),
    INBOX("inbox_item"),

    /** A Google commitment deleted from the app (ADR 0046): local to the device. */
    COMMITMENT("google_trash"),
    ;

    companion object {
        fun ofTable(table: String): TrashKind? = entries.firstOrNull { it.table == table }
    }
}

data class TrashItem(
    val kind: TrashKind,
    val id: String,
    val title: String,
    val deletedAt: Long,
)

/**
 * The Trash (ADR 0014): deleted items still in the database, their permanent deletion and the 30-day
 * retention. Restoring goes through each feature's repository, which knows its own side effects.
 */
class Trash internal constructor(
    private val database: MyRoutinesDatabase,
    driver: SqlDriver,
    private val outbox: SyncOutbox,
    private val clock: Clock,
    private val dispatchers: AppDispatchers,
) {
    private val purger = Purger(database, SqliteTables(driver))

    fun observe(): Flow<List<TrashItem>> =
        database.trashQueries
            .selectItems()
            .asFlow()
            .mapToList(dispatchers.io)
            .map { rows ->
                rows.mapNotNull { row ->
                    val kind = TrashKind.ofTable(row.entity_type) ?: return@mapNotNull null
                    TrashItem(kind, row.id, row.title, row.deleted_at ?: 0)
                }
            }

    /** Deletes [items] for good, with what depends on them; other devices follow through the markers. */
    suspend fun purge(items: List<TrashItem>): Outcome<Unit> =
        database.write(dispatchers) {
            val now = clock.now().toEpochMilliseconds()
            items.forEach { purgeRow(it.kind.table, it.id, now) }
        }

    /**
     * Deletes for good what has been in the Trash longer than [RETENTION_DAYS]. Every device does it on its
     * own and writes the same marker (time = deletion + retention), so the markers never conflict.
     */
    suspend fun purgeExpired(): Outcome<Int> =
        database.write(dispatchers) {
            val cutoff = clock.now().toEpochMilliseconds() - RETENTION_MS
            val expired = database.trashQueries.selectExpired(cutoff).executeAsList()
            expired.forEach { purgeRow(it.entity_type, it.id, (it.deleted_at ?: cutoff) + RETENTION_MS) }
            expired.size
        }

    /** The calendar sync brings the commitment back on Google. */
    suspend fun restoreCommitment(id: String): Outcome<Unit> =
        database.write(dispatchers) { database.googleTrashQueries.askRestore(id) }

    private fun purgeRow(table: String, id: String, purgedAt: Long) {
        // Local to this device: no markers for the others.
        if (table == TrashKind.COMMITMENT.table) {
            database.googleTrashQueries.delete(id)
            return
        }
        purger.purge(table, id, purgedAt).forEach { marker ->
            outbox.record(Purger.MARKERS, marker, 1, SyncOperation.UPSERT, "{}")
        }
    }

    companion object {
        const val RETENTION_DAYS = 30
        private const val RETENTION_MS = RETENTION_DAYS * 24L * 60 * 60 * 1000
    }
}
