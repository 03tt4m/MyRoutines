package it.matteopinna.myroutines.sync.engine

import it.matteopinna.myroutines.core.logging.Logger
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.withTimeoutOrNull

private const val TIMEOUT_MS = 5_000L

/** Takes this device off the cloud list before a sign out; false, and logged, if it could not in time. */
internal suspend fun SyncEngine.removeOwnDevice(deviceId: String, logger: Logger): Boolean {
    val removed =
        try {
            withTimeoutOrNull(TIMEOUT_MS) {
                removeDevice(deviceId)
                true
            } == true
        } catch (error: CancellationException) {
            throw error
        } catch (
            @Suppress("TooGenericExceptionCaught") error: Exception,
        ) {
            logger.warn("Sync", "Could not remove this device from the cloud list: ${error.message}")
            false
        }
    if (!removed) logger.warn("Sync", "Device directory cleanup did not finish before sign out")
    return removed
}
