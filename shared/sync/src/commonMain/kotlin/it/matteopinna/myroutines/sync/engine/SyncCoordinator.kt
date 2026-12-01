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
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock

enum class SyncProblem { OFFLINE, QUOTA, SIGNED_OUT, SERVER, LOCAL }

data class SyncStatus(
    val configured: Boolean,
    val account: Account? = null,
    val running: Boolean = false,
    val lastSuccessAt: Long? = null,
    val problem: SyncProblem? = null,
    /** Set while the free quota is used up: no automatic attempts before this time. */
    val pausedUntil: Long? = null,
    val lastReport: SyncReport? = null,
)

/**
 * When to sync (spec §17): at start, a few seconds after local changes, every few minutes, and on demand.
 * Failures back off; an exhausted quota pauses the cloud until the daily reset, the local data stays usable.
 */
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

    @OptIn(FlowPreview::class)
    fun start() {
        if (started || !config.isComplete) return
        started = true
        // Se c'è una sessione memorizzata, verifica subito che il token sia ancora valido:
        // così la scadenza è segnalata all'apertura, non solo al primo tentativo di sync.
        val initialAccount = auth.account.value
        if (initialAccount != null) {
            scope.launch {
                runCatching { auth.idToken() }.onFailure { error ->
                    if (error is CloudException.SignedOut) {
                        auth.signOut()
                        _status.update {
                            SyncStatus(
                                configured = config.isComplete,
                                account = null,
                                problem = SyncProblem.SIGNED_OUT,
                            )
                        }
                    }
                }
            }
        }
        scope.launch {
            _status.update { it.copy(lastSuccessAt = rows.state()?.lastSuccessAt) }
            for (manual in requests) runOnce(manual)
        }
        scope.launch {
            rows
                .observePendingCount()
                .filter { it > 0 }
                .debounce(CHANGE_DEBOUNCE_MS)
                .collect { request() }
        }
        scope.launch {
            while (true) {
                request()
                delay(PERIOD_MS)
            }
        }
        scope.launch {
            auth.account.collectLatest { account ->
                _status.update { it.copy(account = account) }
                if (account != null && realtime.enabled) {
                    realtime.observe(account.uid).collect { sender ->
                        if (sender != rows.deviceId()) request()
                    }
                }
            }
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
            val deviceRemoved =
                if (auth.account.value == null) {
                    true
                } else {
                    try {
                        withTimeoutOrNull(DEVICE_DIRECTORY_CLEANUP_TIMEOUT_MS) {
                            engine.removeDevice(rows.deviceId())
                            true
                        } == true
                    } catch (error: kotlinx.coroutines.CancellationException) {
                        throw error
                    } catch (error: Exception) {
                        logger.warn(TAG, "Could not remove this device from the cloud list: ${error.message}")
                        false
                    }
                }
            if (!deviceRemoved) logger.warn(TAG, "Device directory cleanup did not finish before sign out")
            auth.signOut()
            rows.forget()
            _status.update { SyncStatus(configured = config.isComplete) }
            deviceRemoved
        }

    suspend fun devices(): List<CloudDevice> = engine.devices()

    suspend fun removeDevice(deviceId: String) {
        mutex.withLock { engine.removeDevice(deviceId) }
    }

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
                if (report.uploaded > 0 && realtime.enabled) {
                    val uid = auth.account.value?.uid
                    if (uid != null) {
                        try {
                            realtime.publish(uid, rows.deviceId())
                        } catch (error: kotlinx.coroutines.CancellationException) {
                            throw error
                        } catch (error: Exception) {
                            logger.warn(TAG, "Realtime sync signal failed: ${error.message}")
                        }
                    }
                }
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
            } catch (error: kotlinx.coroutines.CancellationException) {
                throw error
            } catch (error: Exception) {
                logger.error(TAG, "Sync failed", error)
                fail(error)
            }
        }
    }

    private fun fail(error: Exception): SyncProblem {
        val problem =
            when (error) {
                is CloudException.Offline -> SyncProblem.OFFLINE
                is CloudException.QuotaExceeded -> SyncProblem.QUOTA
                is CloudException.SignedOut -> SyncProblem.SIGNED_OUT
                is CloudException.Server -> SyncProblem.SERVER
                else -> SyncProblem.LOCAL
            }
        val pausedUntil = if (problem == SyncProblem.QUOTA) nextQuotaReset() else null
        _status.update { it.copy(running = false, problem = problem, pausedUntil = pausedUntil) }
        if (problem == SyncProblem.QUOTA || problem == SyncProblem.SIGNED_OUT) return problem
        failures++
        val wait = (BASE_RETRY_MS shl (failures - 1).coerceAtMost(MAX_SHIFT)).coerceAtMost(MAX_RETRY_MS)
        retryJob?.cancel()
        retryJob =
            scope.launch {
                delay(wait)
                request()
            }
        return problem
    }

    /** Firestore free quotas reset at midnight Pacific time. */
    private fun nextQuotaReset(): Long {
        val zone = TimeZone.of("America/Los_Angeles")
        val today = clock.now().toLocalDateTime(zone).date
        return today.plus(DatePeriod(days = 1)).atStartOfDayIn(zone).toEpochMilliseconds()
    }

    private fun now(): Long = clock.now().toEpochMilliseconds()

    private companion object {
        const val TAG = "Sync"
        const val CHANGE_DEBOUNCE_MS = 5_000L
        const val PERIOD_MS = 10 * 60 * 1000L
        const val BASE_RETRY_MS = 60_000L
        const val MAX_RETRY_MS = 30 * 60 * 1000L
        const val MAX_SHIFT = 5
        const val DEVICE_DIRECTORY_CLEANUP_TIMEOUT_MS = 5_000L
    }
}
