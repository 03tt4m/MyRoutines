package it.matteopinna.myroutines.sync.calendar

import it.matteopinna.myroutines.core.logging.Logger
import it.matteopinna.myroutines.sync.auth.SessionTokens
import it.matteopinna.myroutines.sync.engine.SyncProblem
import it.matteopinna.myroutines.sync.engine.retryDelayMs
import it.matteopinna.myroutines.sync.engine.syncProblemOf
import it.matteopinna.myroutines.sync.remote.RealtimeSyncSignal
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Retry, peer notification and optional place import for a Calendar pass. */
internal class CalendarSyncRecovery(
    private val scope: CoroutineScope,
    private val logger: Logger,
    private val auth: SessionTokens,
    private val deviceId: () -> String,
    private val realtime: RealtimeSyncSignal,
    private val placeImport: GooglePlaceImport?,
    private val status: MutableStateFlow<CalendarStatus>,
    private val request: () -> Unit,
) {
    private var failures = 0
    private var retryJob: Job? = null

    fun succeeded() {
        failures = 0
        retryJob?.cancel()
    }

    fun scheduleWriterRetry() = schedule(RETRY_WRITER_MS)

    suspend fun importPlaces() {
        try {
            placeImport?.run()
        } catch (error: CancellationException) {
            throw error
        } catch (
            @Suppress("TooGenericExceptionCaught") error: Exception,
        ) {
            logger.warn(TAG, "Places from Google failed: ${error.message}")
        }
    }

    suspend fun signalOtherDevices() {
        val uid = auth.account.value?.uid ?: return
        try {
            realtime.publish(uid, deviceId())
        } catch (error: CancellationException) {
            throw error
        } catch (
            @Suppress("TooGenericExceptionCaught") error: Exception,
        ) {
            logger.warn(TAG, "Realtime calendar signal failed: ${error.message}")
        }
    }

    fun fail(error: Exception): SyncProblem {
        val problem = syncProblemOf(error)
        status.update { it.copy(running = false, problem = problem) }
        if (problem == SyncProblem.SIGNED_OUT) return problem
        failures++
        schedule(retryDelayMs(failures))
        return problem
    }

    private fun schedule(wait: Long) {
        retryJob?.cancel()
        retryJob =
            scope.launch {
                delay(wait)
                request()
            }
    }

    private companion object {
        const val TAG = "Calendar"
        const val RETRY_WRITER_MS = 10_000L
    }
}
