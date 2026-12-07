package it.matteopinna.myroutines.database.backup

import app.cash.sqldelight.db.SqlDriver
import it.matteopinna.myroutines.core.coroutines.AppDispatchers
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import kotlinx.coroutines.withContext

/** Settings that belong to the device, not to the data: they survive a fresh start. */
private val KEPT_SETTINGS = listOf("appearance.", "lock.", "windows.", "timer.sound_")
private const val IDENTITY = "device_info"
private const val SETTINGS = "app_setting"

/**
 * Empties the local data for a fresh start (ADR 0034). It deletes rows without recording changes, so nothing is
 * sent anywhere; the saved backups are files and stay.
 */
class DataEraser internal constructor(
    private val database: MyRoutinesDatabase,
    private val driver: SqlDriver,
    private val dispatchers: AppDispatchers,
) {
    private val tables = SqliteTables(driver)

    suspend fun erase() {
        withContext(dispatchers.io) {
            val emptied =
                (tables.dataTables() + SqliteTables.LOCAL_ONLY_TABLES)
                    .distinct()
                    .filter { it != IDENTITY && it != SETTINGS }
            database.transaction {
                tables.execute("PRAGMA defer_foreign_keys = ON")
                emptied.forEach { tables.execute("DELETE FROM ${SqliteTables.quote(it)}") }
                val kept = KEPT_SETTINGS.joinToString(" AND ") { "key NOT LIKE '$it%'" }
                tables.execute("DELETE FROM $SETTINGS WHERE $kept")
            }
            driver.notifyListeners(*(emptied + SETTINGS).toTypedArray())
        }
    }
}
