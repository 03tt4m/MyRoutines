package it.matteopinna.myroutines.database.sync

import it.matteopinna.myroutines.database.MyRoutinesDatabase
import kotlin.time.Clock

private const val KEY_FULL_RESYNC = "sync.full_resync_required"
private const val KEY_SETTINGS_SET = "sync.shared_settings_set"

/**
 * Raised when more settings become shared (ADR 0053): the next pass reads everything again, because the
 * download skips what this version did not share, and offers the local values it never sent.
 */
private const val SETTINGS_SET = "2"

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

    /** Set by a restore from backup, or by an update that shares more settings: everything is compared again. */
    fun fullResyncRequested(): Boolean =
        value(KEY_FULL_RESYNC) == "true" || value(KEY_SETTINGS_SET) != SETTINGS_SET

    fun clearFullResync() {
        database.appSettingQueries.upsert(KEY_FULL_RESYNC, "false", now())
        database.appSettingQueries.upsert(KEY_SETTINGS_SET, SETTINGS_SET, now())
    }

    private fun value(key: String): String? = database.appSettingQueries.selectValue(key).executeAsOneOrNull()

    private fun now(): Long = clock.now().toEpochMilliseconds()
}
