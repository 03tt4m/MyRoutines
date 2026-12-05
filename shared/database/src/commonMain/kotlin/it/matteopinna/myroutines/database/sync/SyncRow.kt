package it.matteopinna.myroutines.database.sync

import kotlinx.serialization.json.JsonObject

/** A whole row as it travels: [row] maps every column to its value. */
data class SyncRow(
    val table: String,
    val id: String,
    val updatedAt: Long?,
    val version: Long?,
    val deleted: Boolean,
    val row: JsonObject,
) {
    val key: String get() = "$table/$id"
}

data class RemoteChange(
    val row: SyncRow,
    val deviceId: String,
)

data class OutgoingBatch(
    val rows: List<SyncRow>,
    val outboxIds: List<Long>,
)

data class ApplyReport(
    val applied: Int = 0,
    val conflicts: Int = 0,
    val skipped: Int = 0,
)

data class SyncProgress(
    val accountId: String,
    val cursorTime: String?,
    val cursorName: String?,
    val schemaVersion: Long,
    val lastSuccessAt: Long?,
)

enum class ConflictSide { LOCAL, REMOTE }

enum class ConflictReason { CONCURRENT_EDIT, CONSTRAINT, MISSING_PARENT }

data class SyncConflict(
    val id: String,
    val table: String,
    val rowId: String,
    val loser: ConflictSide,
    val reason: ConflictReason,
    val createdAt: Long,
    val title: String?,
)
