package it.matteopinna.myroutines.database.backup

import app.cash.sqldelight.db.SqlDriver
import it.matteopinna.myroutines.core.coroutines.AppDispatchers
import it.matteopinna.myroutines.core.logging.Logger
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.withContext
import kotlin.time.Clock
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours

/**
 * Daily automatic backup with rotation. Rotation only ever runs after a new backup has been written and
 * verified, and keeps older weekly copies too: a problem noticed late still has a good copy to go back to.
 */
class AutomaticBackups internal constructor(
    private val service: BackupService,
    private val store: BackupStore,
    private val dispatchers: AppDispatchers,
    private val clock: Clock,
    private val logger: Logger,
) {
    suspend fun runIfDue() {
        withContext(dispatchers.io) {
            try {
                val latest = store.list().filter { it.reason == BackupReason.AUTOMATIC }.maxOfOrNull { it.createdAt }
                val now = clock.now().toEpochMilliseconds()
                if (latest != null && now - latest < INTERVAL.inWholeMilliseconds) return@withContext
                service.snapshot(BackupReason.AUTOMATIC).let { BackupWriter.write(store, it) } ?: return@withContext
                rotate(store, logger)
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (
                @Suppress("TooGenericExceptionCaught") error: Exception,
            ) {
                logger.error(TAG, "Automatic backup failed", error)
            }
        }
    }

    companion object {
        private const val TAG = "Backup"
        private val INTERVAL = 20.hours
        private val WEEK = 7.days.inWholeMilliseconds
        private const val KEEP_RECENT = 7
        private const val KEEP_WEEKLY = 4

        /** How many copies of each kind stay. Automatic ones also keep one per week beyond the recent ones. */
        private val KEEP =
            mapOf(
                BackupReason.AUTOMATIC to KEEP_RECENT,
                BackupReason.PRE_MIGRATION to 5,
                BackupReason.PRE_RESTORE to 3,
                BackupReason.MANUAL to 10,
            )

        internal fun rotate(store: BackupStore, logger: Logger) {
            store.list().groupBy { it.reason }.forEach { (reason, backups) ->
                val newestFirst = backups.sortedByDescending { it.createdAt }
                val keep = newestFirst.take(KEEP.getValue(reason)).toMutableSet()
                if (reason == BackupReason.AUTOMATIC) {
                    newestFirst
                        .drop(KEEP_RECENT)
                        .groupBy { it.createdAt / WEEK }
                        .values
                        .take(KEEP_WEEKLY)
                        .forEach { week -> keep += week.first() }
                }
                (newestFirst - keep).forEach {
                    logger.info(TAG, "Rotating out ${it.name}")
                    store.delete(it.name)
                }
            }
        }

        /**
         * Called by the platform drivers before migrating: saves the data with the old schema. Failing
         * here must not block the app, so errors are logged and the migration goes on.
         */
        fun beforeMigration(driver: SqlDriver, store: BackupStore, clock: Clock, logger: Logger) {
            try {
                val tables = SqliteTables(driver)
                val version = tables.userVersion()
                if (version == 0L || version >= MyRoutinesDatabase.Schema.version) return
                val snapshot =
                    BackupSnapshot(
                        schemaVersion = version,
                        createdAt = clock.now().toEpochMilliseconds(),
                        reason = BackupReason.PRE_MIGRATION,
                        schema = tables.schemaObjects(),
                        tables = tables.dataTables().map(tables::read),
                    )
                val name = BackupWriter.write(store, snapshot)
                logger.info(TAG, "Pre-migration backup: $name")
                rotate(store, logger)
            } catch (
                @Suppress("TooGenericExceptionCaught") error: Exception,
            ) {
                logger.error(TAG, "Pre-migration backup failed", error)
            }
        }
    }
}
