package it.matteopinna.myroutines.database.backup

import app.cash.sqldelight.db.SqlDriver
import it.matteopinna.myroutines.core.coroutines.AppDispatchers
import it.matteopinna.myroutines.core.error.AppError
import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.core.storage.SharedSettings
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import it.matteopinna.myroutines.database.SyncOutbox
import it.matteopinna.myroutines.database.sync.SyncTableRows
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.withContext
import kotlin.time.Clock

/**
 * Brings back some areas of a backup without removing anything: missing items return and changed ones go back to
 * the backed-up version, as new local changes so that sync carries them to the other devices. Items deleted for
 * good stay deleted (ADR 0031).
 */
class SelectiveRestore internal constructor(
    private val database: MyRoutinesDatabase,
    private val driver: SqlDriver,
    outbox: SyncOutbox,
    clock: Clock,
    private val dispatchers: AppDispatchers,
    private val backups: BackupService,
    sharedSettings: () -> SharedSettings,
) {
    private val rows = SyncTableRows(SqliteTables(driver), outbox, clock, sharedSettings)

    /** Returns how many items were added or changed. The current data is saved first. */
    suspend fun restore(preview: BackupPreview, areas: Set<RestoreArea>): Outcome<Int> {
        val saved = backups.saveToStore(BackupReason.PRE_RESTORE)
        if (saved is Outcome.Failure) return saved
        return withContext(dispatchers.io) {
            try {
                Outcome.Success(apply(preview, areas))
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (
                @Suppress("TooGenericExceptionCaught") error: Exception,
            ) {
                Outcome.Failure(AppError.Storage(error.message ?: "Restore failed", error))
            }
        }
    }

    private fun apply(preview: BackupPreview, areas: Set<RestoreArea>): Int {
        val merge = RowRecovery(database, rows, BackupRows(preview.snapshot.tables, rows))
        val chosen = areas.flatMap { it.tables }.toSet()
        database.transaction {
            rows.tables.execute("PRAGMA defer_foreign_keys = ON")
            merge.recover(chosen)
            val violations = rows.tables.relations.foreignKeyViolations()
            if (violations.isNotEmpty()) throw BackupFormatException(violations.keys.joinToString())
        }
        if (merge.touched.isNotEmpty()) driver.notifyListeners(*(merge.touched + "sync_outbox").toTypedArray())
        return merge.changed
    }
}
