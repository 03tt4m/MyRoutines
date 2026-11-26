package it.matteopinna.myroutines.database.backup

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonPrimitive

/** Why a backup exists. Automatic kinds are rotated separately, so one kind never pushes out another. */
enum class BackupReason { MANUAL, AUTOMATIC, PRE_MIGRATION, PRE_RESTORE }

/**
 * Complete, self-describing copy of the user data (ADR 0004). The schema travels with the rows, so a
 * backup made by an older app can be upgraded through the normal migrations before it is restored.
 */
@Serializable
data class BackupSnapshot(
    val format: String = FORMAT_ID,
    val formatVersion: Int = FORMAT_VERSION,
    val schemaVersion: Long,
    val createdAt: Long,
    val reason: BackupReason,
    val deviceId: String? = null,
    val schema: List<SchemaObject>,
    val tables: List<TableData>,
    /** CRC-32 of the snapshot encoded with an empty checksum: catches truncated or edited files. */
    val checksum: String = "",
) {
    companion object {
        const val FORMAT_ID = "myroutines-backup"
        const val FORMAT_VERSION = 1
    }
}

@Serializable
data class SchemaObject(
    val type: String,
    val name: String,
    val sql: String,
)

/** Rows hold JSON primitives in column order; SQL NULL is JsonNull, BLOBs are Base64 strings. */
@Serializable
data class TableData(
    val name: String,
    val columns: List<String>,
    val rows: List<List<JsonPrimitive>>,
)
