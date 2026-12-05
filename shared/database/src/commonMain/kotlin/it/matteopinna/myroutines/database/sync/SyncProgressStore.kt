package it.matteopinna.myroutines.database.sync

import it.matteopinna.myroutines.database.MyRoutinesDatabase
import kotlin.time.Clock

private const val KEY_FULL_RESYNC = "sync.full_resync_required"

/** How far this device has synced, and whether a restore asks for everything to be uploaded again. */
internal class SyncProgressStore(
    private val database: MyRoutinesDatabase,
    private val clock: Clock,
) {
    fun state(): SyncProgress? =
        database.syncStateQueries.select().executeAsOneOrNull()?.let {
            SyncProgress(it.account_id, it.cursor_time, it.cursor_name, it.schema_version, it.last_success_at)
        }

    fun startOver(accountId: String, schemaVersion: Long) {
        database.syncStateQueries.start(accountId, schemaVersion, now())
    }

    fun saveCursor(time: String, name: String) {
        database.syncStateQueries.saveCursor(time, name, now())
    }

    fun markSuccess() {
        database.syncStateQueries.markSuccess(now(), now())
    }

    fun forget() {
        database.syncStateQueries.clear()
    }

    /** Set by a restore from backup: the restored rows must all be uploaded again. */
    fun fullResyncRequested(): Boolean =
        database.appSettingQueries.selectValue(KEY_FULL_RESYNC).executeAsOneOrNull() == "true"

    fun clearFullResync() {
        database.appSettingQueries.upsert(KEY_FULL_RESYNC, "false", now())
    }

    private fun now(): Long = clock.now().toEpochMilliseconds()
}
