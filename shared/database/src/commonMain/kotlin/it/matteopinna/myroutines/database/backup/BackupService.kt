package it.matteopinna.myroutines.database.backup

import app.cash.sqldelight.db.SqlDriver
import it.matteopinna.myroutines.core.coroutines.AppDispatchers
import it.matteopinna.myroutines.core.error.AppError
import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.database.DeviceIdentity
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.withContext
import kotlin.time.Clock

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

/**
 * Complete JSON backup and verified restore (spec §20, ADR 0004). A restore is first rehearsed and rolled
 * back; the real one runs only after the current data is saved as a pre-restore backup.
 */
class BackupService internal constructor(
    private val database: MyRoutinesDatabase,
    private val driver: SqlDriver,
    private val store: BackupStore,
    private val scratchDrivers: ScratchDriverFactory,
    private val deviceIdentity: DeviceIdentity,
    private val dispatchers: AppDispatchers,
    private val clock: Clock,
) {
    private val tables = SqliteTables(driver)
    private val currentVersion: Long get() = MyRoutinesDatabase.Schema.version

    suspend fun exportJson(): Outcome<ByteArray> = io { BackupCodec.encode(snapshot(BackupReason.MANUAL)) }

    /** Saves a copy in the app's backup folder; returns its name. */
    suspend fun saveToStore(reason: BackupReason): Outcome<String> = io { saveToStoreNow(reason) }

    suspend fun storedBackups(): List<StoredBackup> =
        withContext(dispatchers.io) { store.list().sortedByDescending { it.createdAt } }

    suspend fun readStored(name: String): Outcome<ByteArray> = io { store.read(name) }

    suspend fun inspect(bytes: ByteArray): BackupInspection = withContext(dispatchers.io) { inspectNow(bytes) }

    /** Replaces all data with [preview]. The current data is saved first; if that fails nothing changes. */
    suspend fun restore(preview: BackupPreview): Outcome<Unit> =
        io {
            saveToStoreNow(BackupReason.PRE_RESTORE)
            val restored =
                preview.snapshot.tables
                    .map { it.name }
                    .toSet() + tables.dataTables()
            database.transaction {
                tables.replaceAll(preview.snapshot.tables)
                val violations = tables.foreignKeyViolations()
                if (violations.isNotEmpty()) throw BackupFormatException(violations.keys.joinToString())
                // Restored rows replace whatever was waiting to sync; the sync must push everything again.
                database.syncOutboxQueries.deleteAll()
                database.appSettingQueries.upsert(KEY_FULL_RESYNC, "true", clock.now().toEpochMilliseconds())
            }
            // Raw statements bypass the generated queries, so observers are told here.
            driver.notifyListeners(*restored.toTypedArray(), "sync_outbox", "app_setting")
        }

    internal fun snapshot(reason: BackupReason): BackupSnapshot =
        database.transactionWithResult {
            BackupSnapshot(
                schemaVersion = currentVersion,
                createdAt = clock.now().toEpochMilliseconds(),
                reason = reason,
                deviceId = deviceIdentity.deviceId(),
                schema = tables.schemaObjects(),
                tables = tables.dataTables().map(tables::read),
            )
        }

    private fun saveToStoreNow(reason: BackupReason): String {
        val snapshot = snapshot(reason)
        return BackupWriter.write(store, snapshot) ?: throw IllegalStateException("Backup not written")
    }

    private fun inspectNow(bytes: ByteArray): BackupInspection {
        val decoded =
            when (val result = BackupCodec.decode(bytes)) {
                is BackupCodec.DecodeResult.Valid -> result.snapshot
                BackupCodec.DecodeResult.NotABackup -> return BackupInspection.Rejected(RejectReason.NOT_A_BACKUP)
                BackupCodec.DecodeResult.Damaged -> return BackupInspection.Rejected(RejectReason.DAMAGED)
                BackupCodec.DecodeResult.TooNew -> return BackupInspection.Rejected(RejectReason.NEWER_APP)
            }
        if (decoded.schemaVersion > currentVersion) return BackupInspection.Rejected(RejectReason.NEWER_APP)
        return try {
            val snapshot = if (decoded.schemaVersion < currentVersion) upgrade(decoded) else decoded
            rehearse(snapshot)
            BackupInspection.Ready(
                BackupPreview(
                    createdAt = decoded.createdAt,
                    reason = decoded.reason,
                    schemaVersion = decoded.schemaVersion,
                    fromOtherDevice = decoded.deviceId != null && decoded.deviceId != deviceIdentity.deviceId(),
                    tables =
                        snapshot.tables.filter { it.rows.isNotEmpty() }.map {
                            TableCount(
                                it.name,
                                it.rows.size.toLong(),
                            )
                        },
                    snapshot = snapshot,
                ),
            )
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (error: Exception) {
            BackupInspection.Rejected(RejectReason.INCONSISTENT, error.message)
        }
    }

    /** Restores inside a transaction that is always rolled back: proves the real restore will work. */
    private fun rehearse(snapshot: BackupSnapshot) {
        var violations = emptyMap<String, Int>()
        database.transaction {
            tables.replaceAll(snapshot.tables)
            violations = tables.foreignKeyViolations()
            rollback()
        }
        if (violations.isNotEmpty()) {
            throw BackupFormatException(violations.entries.joinToString { "${it.key} (${it.value})" })
        }
    }

    /**
     * Brings an older backup to the current schema: rebuilds it in a scratch database with its own schema,
     * runs the app's migrations, then reads it back.
     */
    private fun upgrade(old: BackupSnapshot): BackupSnapshot {
        val scratch = scratchDrivers.create()
        try {
            val scratchTables = SqliteTables(scratch)
            old.schema.forEach { scratchTables.execute(it.sql) }
            old.tables.forEach(scratchTables::insert)
            scratchTables.setUserVersion(old.schemaVersion)
            MyRoutinesDatabase.Schema.migrate(scratch, old.schemaVersion, currentVersion)
            return old.copy(
                schemaVersion = currentVersion,
                schema = scratchTables.schemaObjects(),
                tables = scratchTables.dataTables().map(scratchTables::read),
            )
        } finally {
            scratch.close()
        }
    }

    private suspend fun <T> io(block: () -> T): Outcome<T> =
        withContext(dispatchers.io) {
            try {
                Outcome.Success(block())
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (error: Exception) {
                Outcome.Failure(AppError.Storage(error.message ?: "Backup failed", error))
            }
        }

    companion object {
        /** Set after a restore: the future sync must re-upload everything instead of the outbox. */
        const val KEY_FULL_RESYNC = "sync.full_resync_required"
    }
}

/** A blank in-memory database, used to upgrade old backups without touching the real one. */
fun interface ScratchDriverFactory {
    fun create(): SqlDriver
}

/** Writes a snapshot to the store under a fresh name and keeps it only if it reads back intact. */
internal object BackupWriter {
    private const val MAX_NAME_ATTEMPTS = 20

    fun write(store: BackupStore, snapshot: BackupSnapshot): String? {
        val bytes = BackupCodec.encode(snapshot)
        val verify = { written: ByteArray -> BackupCodec.decode(written) is BackupCodec.DecodeResult.Valid }
        for (attempt in 1..MAX_NAME_ATTEMPTS) {
            val name = BackupFileName.of(snapshot.reason, snapshot.createdAt, snapshot.schemaVersion, attempt)
            if (store.writeNew(name, bytes, verify)) return name
        }
        return null
    }
}
