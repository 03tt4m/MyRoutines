package it.matteopinna.myroutines.database.sync

import it.matteopinna.myroutines.core.storage.SharedSettings
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import it.matteopinna.myroutines.database.SyncOperation
import it.matteopinna.myroutines.database.SyncOutbox
import it.matteopinna.myroutines.database.backup.SqliteTables
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.longOrNull
import kotlin.time.Clock

private const val SETTINGS = "app_setting"
internal const val UPDATED_AT = "updated_at"
internal const val VERSION = "version"
private const val DELETED_AT = "deleted_at"

/** Device-local even with a text key: notification history belongs to the device that showed it. */
private val DEVICE_LOCAL = setOf("notification_entry", "automation_run")

/** Queries that read sync tables directly, refreshed after a merge. */
internal val SYNC_NOTIFIED = arrayOf("sync_outbox", "sync_conflict")

/** The synced tables as whole rows: which travel, how they are read and how they are queued. */
internal class SyncTableRows(
    val tables: SqliteTables,
    private val outbox: SyncOutbox,
    private val clock: Clock,
    private val sharedSettings: () -> SharedSettings,
) {
    val schemaVersion: Long get() = MyRoutinesDatabase.Schema.version

    val keyColumns: Map<String, String> by lazy {
        tables
            .dataTables()
            .filter { it !in DEVICE_LOCAL }
            .mapNotNull { table ->
                tables.primaryKey(table)?.takeIf { tables.columns(table)[it] == "TEXT" }?.let {
                    table to
                        it
                }
            }.toMap()
    }

    /**
     * Tables shared across devices: a single text primary key (an integer key would clash between devices)
     * and not device-local. Settings take part only for the keys declared shared.
     */
    fun syncedTables(): Set<String> = keyColumns.keys

    fun key(table: String): String = keyColumns.getValue(table)

    /** Settings rows travel only for shared keys; every other row of a synced table does. */
    fun isShared(table: String, id: String): Boolean = table != SETTINGS || id in sharedSettings()

    fun toSyncRow(table: String, data: Map<String, JsonPrimitive>): SyncRow =
        SyncRow(
            table = table,
            id = data.getValue(key(table)).content,
            updatedAt = data.long(UPDATED_AT),
            version = data.long(VERSION),
            deleted = data[DELETED_AT]?.longOrNull != null,
            row = JsonObject(data),
        )

    fun readRow(table: String, id: String): SyncRow? =
        tables.readRow(table, key(table), id)?.let { toSyncRow(table, it) }

    fun record(row: SyncRow) {
        outbox.record(
            entityType = row.table,
            entityId = row.id,
            entityVersion = row.version ?: row.updatedAt ?: now(),
            operation = if (row.deleted) SyncOperation.DELETE else SyncOperation.UPSERT,
            payload = row.row.toString(),
            payloadVersion = schemaVersion,
        )
    }

    fun now(): Long = clock.now().toEpochMilliseconds()
}

internal fun Map<String, JsonPrimitive>.long(column: String): Long? = this[column]?.longOrNull

/** A statement refused by a constraint of the schema, wherever the driver put the reason. */
internal fun isConstraint(error: Throwable): Boolean =
    generateSequence(error) { it.cause }.any { it.message.orEmpty().contains("constraint", ignoreCase = true) }
