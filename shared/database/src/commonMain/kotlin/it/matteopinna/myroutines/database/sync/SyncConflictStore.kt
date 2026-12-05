package it.matteopinna.myroutines.database.sync

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import app.cash.sqldelight.db.SqlDriver
import it.matteopinna.myroutines.core.coroutines.AppDispatchers
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import it.matteopinna.myroutines.database.Sync_conflict
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlin.time.Clock

private val TITLE_COLUMNS = listOf("title", "name", "text", "label")

private val json = Json

/** The versions set aside by merges: listing, restoring and dismissing them. */
internal class SyncConflictStore(
    private val database: MyRoutinesDatabase,
    private val driver: SqlDriver,
    private val rows: SyncTableRows,
    private val clock: Clock,
    private val dispatchers: AppDispatchers,
) {
    private val tables = rows.tables

    fun observeConflicts(): Flow<List<SyncConflict>> =
        database.syncConflictQueries
            .selectOpen()
            .asFlow()
            .mapToList(dispatchers.io)
            .map { rows -> rows.map(::toConflict) }

    private fun toConflict(row: Sync_conflict): SyncConflict =
        SyncConflict(
            id = row.id,
            table = row.entity_type,
            rowId = row.entity_id,
            loser = ConflictSide.valueOf(row.loser),
            reason = ConflictReason.valueOf(row.reason),
            createdAt = row.created_at,
            title = titleOf(json.parseToJsonElement(row.loser_row).jsonObject),
        )

    /** Brings the losing version back as a new local change, which then syncs normally. */
    fun restore(conflictId: String) {
        database.transaction {
            val conflict =
                database.syncConflictQueries.selectById(conflictId).executeAsOneOrNull() ?: return@transaction
            val table = conflict.entity_type
            if (table !in rows.syncedTables()) return@transaction
            val saved = json.parseToJsonElement(conflict.loser_row).jsonObject.mapValues { it.value.jsonPrimitive }
            val current = tables.readRow(table, rows.key(table), conflict.entity_id)
            val version = maxOf(current?.long(VERSION) ?: 0, saved.long(VERSION) ?: 0) + 1
            val restored =
                saved.toMutableMap().apply {
                    if (containsKey(UPDATED_AT) ||
                        current?.containsKey(UPDATED_AT) == true
                    ) {
                        put(UPDATED_AT, JsonPrimitive(now()))
                    }
                    if (containsKey(VERSION) ||
                        current?.containsKey(VERSION) == true
                    ) {
                        put(VERSION, JsonPrimitive(version))
                    }
                }
            tables.execute("PRAGMA defer_foreign_keys = ON")
            tables.upsert(table, rows.key(table), restored)
            rows.record(rows.toSyncRow(table, restored))
            database.syncConflictQueries.resolve(now(), conflictId)
            driver.notifyListeners(table, *SYNC_NOTIFIED)
        }
    }

    fun dismiss(conflictId: String) {
        database.syncConflictQueries.resolve(now(), conflictId)
    }

    fun dismissAll() {
        database.syncConflictQueries.resolveAll(now())
    }

    private fun now(): Long = clock.now().toEpochMilliseconds()

    private fun titleOf(row: JsonObject): String? =
        TITLE_COLUMNS.firstNotNullOfOrNull { column -> row[column]?.jsonPrimitive?.takeIf { it.isString }?.content }
}
