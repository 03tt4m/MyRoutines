package it.matteopinna.myroutines.database.backup

/** What a backup file contains, checked and ready to restore. */
class BackupPreview internal constructor(
    val createdAt: Long,
    val reason: BackupReason,
    val schemaVersion: Long,
    val fromOtherDevice: Boolean,
    /** Rows per table, only tables with data. */
    val tables: List<TableCount>,
    internal val snapshot: BackupSnapshot,
) {
    val totalRows: Long get() = tables.sumOf { it.rows }
}

data class TableCount(
    val table: String,
    val rows: Long,
)

sealed interface BackupInspection {
    data class Ready(
        val preview: BackupPreview,
    ) : BackupInspection

    data class Rejected(
        val reason: RejectReason,
        val detail: String? = null,
    ) : BackupInspection
}

enum class RejectReason {
    /** Not JSON, or not a MyRoutines backup. */
    NOT_A_BACKUP,

    /** Checksum mismatch: the file was truncated or edited. */
    DAMAGED,

    /** Made by a newer app: update the app first. */
    NEWER_APP,

    /** Readable, but the data would break the database (missing parents, invalid values). */
    INCONSISTENT,
}
