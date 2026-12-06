package it.matteopinna.myroutines.sync.engine

import it.matteopinna.myroutines.core.logging.Logger
import it.matteopinna.myroutines.database.sync.SyncRows
import it.matteopinna.myroutines.sync.auth.Account
import it.matteopinna.myroutines.sync.auth.FirebaseAuth
import it.matteopinna.myroutines.sync.auth.GoogleSignIn
import it.matteopinna.myroutines.sync.config.SyncConfig
import it.matteopinna.myroutines.sync.remote.CloudDevice
import it.matteopinna.myroutines.sync.remote.CloudException
import it.matteopinna.myroutines.sync.remote.DisabledRealtimeSyncSignal
import it.matteopinna.myroutines.sync.remote.RealtimeSyncSignal
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.time.Clock

/** When to sync (spec §17): at start, after local changes, periodically and on demand, backing off on failures. */
@Suppress("TooGenericExceptionCaught") // Boundary of the sync: any failure becomes a status.
class SyncCoordinator(
    private val engine: SyncEngine,
    private val auth: FirebaseAuth,
    private val rows: SyncRows,
    private val config: SyncConfig,
    private val scope: CoroutineScope,
    private val clock: Clock,
    private val logger: Logger,
    private val realtime: RealtimeSyncSignal = DisabledRealtimeSyncSignal,
) {
    private val requests = Channel<Boolean>(Channel.CONFLATED)
    private val mutex = Mutex()
    private var failures = 0
    private var retryJob: Job? = null
    private var started = false
    private val _status = MutableStateFlow(SyncStatus(configured = config.isComplete, account = auth.account.value))

    val status: StateFlow<SyncStatus> = _status.asStateFlow()

    fun start() {
        if (started || !config.isComplete) return
        started = true
        // Se c'è una sessione memorizzata, verifica subito che il token sia ancora valido:
        // così la scadenza è segnalata all'apertura, non solo al primo tentativo di sync.
        scope.verifyStoredSession(auth) {
            _status.update {
                SyncStatus(
                    configured = config.isComplete,
                    account = null,
                    problem = SyncProblem.SIGNED_OUT,
                )
            }
        }
        scope.launch {
            _status.update { it.copy(lastSuccessAt = rows.state()?.lastSuccessAt) }
            for (manual in requests) runOnce(manual)
        }
        scope.launchSyncTriggers(rows, auth, realtime, ::request) { account ->
            _status.update { it.copy(account = account) }
        }
    }

    /** Asks for a sync; [manual] ignores the quota pause and the backoff. */
    fun request(manual: Boolean = false) {
        requests.trySend(manual)
    }

    suspend fun signIn(google: GoogleSignIn): Account {
        val account = auth.signIn(google.idToken())
        failures = 0
        _status.update { it.copy(account = account, problem = null, pausedUntil = null) }
        request(manual = true)
        return account
    }

    /** Ends the session here. Local data stays; the next sign-in merges it with the cloud. */
    suspend fun signOut(): Boolean =
        mutex.withLock {
            val deviceRemoved = auth.account.value == null || removeThisDevice()
            if (!deviceRemoved) logger.warn(TAG, "Device directory cleanup did not finish before sign out")
            auth.signOut()
            rows.forget()
            _status.update { SyncStatus(configured = config.isComplete) }
            deviceRemoved
        }

    private suspend fun removeThisDevice(): Boolean =
        try {
            withTimeoutOrNull(DEVICE_DIRECTORY_CLEANUP_TIMEOUT_MS) {
                engine.removeDevice(rows.deviceId())
                true
            } == true
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            logger.warn(TAG, "Could not remove this device from the cloud list: ${error.message}")
            false
        }

    suspend fun devices(): List<CloudDevice> = engine.devices()

    suspend fun removeDevice(deviceId: String) {
        mutex.withLock { engine.removeDevice(deviceId) }
    }

    /** True if the device is now blocked at the rules; false if it only left the list (ADR 0026). */
    suspend fun revokeDevice(device: CloudDevice): Boolean = mutex.withLock { engine.revokeDevice(device) }

    /**
     * One pass for a background job (WorkManager). Waits for a pass already running, respects the quota pause.
     * Returns the problem that stopped it, or null when the data is aligned (or there is nothing to do).
     */
    suspend fun syncOnce(): SyncProblem? = runOnce(manual = false)

    private suspend fun runOnce(manual: Boolean): SyncProblem? {
        if (!config.isComplete || auth.account.value == null) return null
        val paused = _status.value.pausedUntil
        if (!manual && paused != null && paused > now()) return SyncProblem.QUOTA
        return mutex.withLock {
            _status.update { it.copy(running = true) }
            try {
                val report = engine.run()
                if (report.uploaded > 0 && realtime.enabled) signalOtherDevices()
                failures = 0
                retryJob?.cancel()
                _status.update {
                    it.copy(
                        running = false,
                        problem = null,
                        pausedUntil = null,
                        lastSuccessAt = now(),
                        lastReport = report,
                    )
                }
                null
            } catch (error: CloudException) {
                logger.warn(TAG, "Sync failed: ${error.message}")
                fail(error)
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                logger.error(TAG, "Sync failed", error)
                fail(error)
            }
        }
    }

    private suspend fun signalOtherDevices() {
        val uid = auth.account.value?.uid ?: return
        try {
            realtime.publish(uid, rows.deviceId())
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            logger.warn(TAG, "Realtime sync signal failed: ${error.message}")
        }
    }

    private suspend fun fail(error: Exception): SyncProblem {
        val problem = syncProblemOf(error)
        if (error is CloudException.AccessDenied) {
            // This session was revoked from another device: end it here as if it had expired. Local data stays.
            auth.signOut()
            rows.forget()
            _status.update { SyncStatus(configured = config.isComplete, problem = SyncProblem.SIGNED_OUT) }
            return problem
        }
        val pausedUntil = if (problem == SyncProblem.QUOTA) nextQuotaReset(clock) else null
        _status.update { it.copy(running = false, problem = problem, pausedUntil = pausedUntil) }
        if (problem == SyncProblem.QUOTA || problem == SyncProblem.SIGNED_OUT) return problem
        failures++
        val wait = retryDelayMs(failures)
        retryJob?.cancel()
        retryJob =
            scope.launch {
                delay(wait)
                request()
            }
        return problem
    }

    private fun now(): Long = clock.now().toEpochMilliseconds()

    private companion object {
        const val TAG = "Sync"
        const val DEVICE_DIRECTORY_CLEANUP_TIMEOUT_MS = 5_000L
    }
}
