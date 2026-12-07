package it.matteopinna.myroutines.sync.reset

import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.core.logging.Logger
import it.matteopinna.myroutines.database.backup.BackupReason
import it.matteopinna.myroutines.database.backup.BackupService
import it.matteopinna.myroutines.database.backup.DataEraser
import it.matteopinna.myroutines.sync.calendar.CalendarCoordinator
import it.matteopinna.myroutines.sync.engine.SyncCoordinator
import it.matteopinna.myroutines.sync.remote.CloudException
import it.matteopinna.myroutines.sync.tasks.TasksCoordinator

enum class ResetResult {
    DONE,

    /** No backup could be saved, so nothing was deleted. */
    BACKUP_FAILED,

    /** The cloud deletion did not finish: the device was not touched, and trying again completes it. */
    CLOUD_FAILED,
}

/**
 * Deletes the cloud data, the local data or both (ADR 0034), always after a backup. Google Calendar and Google
 * Tasks are never written: for a local reset they are disconnected first, so that no pass runs on emptied data.
 */
class DataReset(
    private val sync: SyncCoordinator,
    private val calendar: CalendarCoordinator,
    private val tasks: TasksCoordinator,
    private val backups: BackupService,
    private val eraser: DataEraser,
    private val logger: Logger,
) {
    suspend fun run(cloud: Boolean, device: Boolean): ResetResult {
        if (backups.saveToStore(BackupReason.PRE_RESTORE) is Outcome.Failure) return ResetResult.BACKUP_FAILED
        if (cloud) {
            try {
                sync.deleteCloudData()
            } catch (error: CloudException) {
                logger.warn("Reset", "Cloud deletion failed: ${error.message}")
                return ResetResult.CLOUD_FAILED
            }
        }
        if (device) {
            // Signed out first, or the next pass would bring everything back.
            if (!cloud) sync.signOut()
            calendar.disconnect()
            tasks.disconnect()
            eraser.erase()
        }
        return ResetResult.DONE
    }
}
