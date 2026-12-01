package it.matteopinna.myroutines.sync.calendar

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToOne
import it.matteopinna.myroutines.core.logging.Logger
import it.matteopinna.myroutines.core.storage.KeyValueStore
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import it.matteopinna.myroutines.sync.auth.SessionTokens
import it.matteopinna.myroutines.sync.engine.SyncProblem
import it.matteopinna.myroutines.sync.remote.CloudException
import it.matteopinna.myroutines.sync.remote.DisabledRealtimeSyncSignal
import it.matteopinna.myroutines.sync.remote.RealtimeSyncSignal
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlin.time.Clock

data class CalendarStatus(
    val available: Boolean,
    /** The connected Google account; null when Calendar is not connected on this device. */
    val email: String? = null,
    val running: Boolean = false,
    val lastSuccessAt: Long? = null,
    val problem: SyncProblem? = null,
    val lastReport: CalendarReport? = null,
)

/**
 * When to talk to Google Calendar (ADR 0008): at start, a few seconds after a local change, every ten minutes
 * while the app runs, when it comes back to the foreground, and on demand. Failures back off.
 */
class CalendarCoordinator internal constructor(
    private val sync: GoogleCalendarSync,
    private val tokens: CalendarTokens,
    private val settings: KeyValueStore,
    private val database: MyRoutinesDatabase,
    private val scope: CoroutineScope,
    private val clock: Clock,
    private val logger: Logger,
    private val auth: SessionTokens,
    private val realtime: RealtimeSyncSignal = DisabledRealtimeSyncSignal,
) {
    private val requests = Channel<Unit>(Channel.CONFLATED)
    private val mutex = Mutex()
    private var failures = 0
    private var retryJob: Job? = null
    private var started = false
    private val _status = MutableStateFlow(CalendarStatus(available = tokens.available))

    val status: StateFlow<CalendarStatus> = _status.asStateFlow()

    @OptIn(FlowPreview::class)
    fun start() {
        if (started || !tokens.available) return
        started = true
        scope.launch {
            val email = settings.observe(KEY_ACCOUNT).first()?.takeIf { it.isNotBlank() }
            _status.update { it.copy(email = email) }
            for (request in requests) runOnce()
        }
        // Realtime: quando un altro dispositivo modifica il calendario, sincronizza subito anche qui.
        scope.launch {
            auth.account.collectLatest { account ->
                if (account != null && realtime.enabled) {
                    realtime.observe(account.uid).collect { _ ->
                        request()
                    }
                }
            }
        }
        scope.launch {
            database.googleCalendarQueries
                .countPending()
                .asFlow()
                .mapToOne(Dispatchers.Default)
                .filter { it > 0 }
                .debounce(CHANGE_DEBOUNCE_MS)
                .collect { request() }
        }
        scope.launch {
            // Copies of internal events and scheduled routines: the copier decides whether there is anything to do.
            database.googleCopyQueries
                .lastCopyableChange()
                .asFlow()
                .mapToOne(Dispatchers.Default)
                .drop(1)
                .debounce(CHANGE_DEBOUNCE_MS)
                .collect { request() }
        }
        scope.launch {
            while (true) {
                request()
                delay(PERIOD_MS)
            }
        }
    }

    fun request() {
        requests.trySend(Unit)
    }

    /**
     * One pass for a background job (WorkManager, step 22i), also before [start] has read the account. Waits for
     * a pass already running and skips when one ended well less than [FRESH_MS] ago, as happens when the job
     * itself starts the process. Returns the problem that stopped it, or null when aligned or not connected.
     */
    suspend fun syncOnce(): SyncProblem? {
        if (!tokens.available) return null
        if (_status.value.email == null) {
            val email = settings.observe(KEY_ACCOUNT).first()?.takeIf { it.isNotBlank() } ?: return null
            _status.update { if (it.email == null) it.copy(email = email) else it }
        }
        return runOnce(skipIfFresh = true)
    }

    /** Runs the platform's consent screen, then the first download. */
    suspend fun connect(consent: CalendarConsent) {
        consent.grant()
        val email = sync.accountEmail().orEmpty()
        settings.put(KEY_ACCOUNT, email)
        failures = 0
        _status.update { it.copy(email = email, problem = null) }
        if (!started) start()
        request()
    }

    /** Revokes access and drops the cache. Local changes not yet sent are lost, the UI warns first. */
    suspend fun disconnect() {
        mutex.withLock {
            runCatching { tokens.revoke() }.onFailure { logger.warn(TAG, "Revoke failed: ${it.message}") }
            database.transaction {
                database.googleCalendarQueries.deleteAllGoogleEventImports()
                database.googleCalendarQueries.deleteAllEvents()
                database.googleCalendarQueries.deleteAllCalendars()
            }
            settings.put(KEY_ACCOUNT, "")
            _status.update { CalendarStatus(available = tokens.available) }
        }
    }

    private suspend fun runOnce(skipIfFresh: Boolean = false): SyncProblem? {
        if (_status.value.email == null) return null
        return mutex.withLock {
            val last = _status.value.lastSuccessAt
            if (skipIfFresh && last != null && clock.now().toEpochMilliseconds() - last < FRESH_MS) {
                return@withLock null
            }
            _status.update { it.copy(running = true) }
            try {
                val report = sync.run()
                failures = 0
                retryJob?.cancel()
                _status.update {
                    it.copy(
                        running = false,
                        problem = null,
                        lastSuccessAt = clock.now().toEpochMilliseconds(),
                        lastReport = report,
                    )
                }
                // Avvisa gli altri dispositivi che ci sono modifiche: la sync tra dispositivi è così più rapida.
                if ((report.uploaded + report.downloaded) > 0) {
                    val uid = auth.account.value?.uid
                    if (uid != null) {
                        try {
                            realtime.publish(uid, uid)
                        } catch (error: Exception) {
                            logger.warn(TAG, "Realtime calendar signal failed: ${error.message}")
                        }
                    }
                }
                null
            } catch (error: CancellationException) {
                throw error
            } catch (error: CloudException) {
                logger.warn(TAG, "Calendar sync failed: ${error.message}")
                fail(error)
            } catch (error: Exception) {
                logger.error(TAG, "Calendar sync failed", error)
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
        _status.update { it.copy(running = false, problem = problem) }
        if (problem == SyncProblem.SIGNED_OUT) return problem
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

    private companion object {
        const val TAG = "Calendar"
        const val KEY_ACCOUNT = "google_calendar.account"
        const val CHANGE_DEBOUNCE_MS = 1_000L
        const val PERIOD_MS = 10 * 60 * 1000L
        const val BASE_RETRY_MS = 60_000L
        const val MAX_RETRY_MS = 30 * 60 * 1000L
        const val MAX_SHIFT = 5
        const val FRESH_MS = 60_000L
    }
}
