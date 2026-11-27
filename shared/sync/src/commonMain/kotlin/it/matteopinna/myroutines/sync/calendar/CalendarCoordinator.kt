package it.matteopinna.myroutines.sync.calendar

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToOne
import it.matteopinna.myroutines.core.logging.Logger
import it.matteopinna.myroutines.core.storage.KeyValueStore
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import it.matteopinna.myroutines.sync.engine.SyncProblem
import it.matteopinna.myroutines.sync.remote.CloudException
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
            // Copies of internal events (step 22e): the copier itself decides whether there is anything to do.
            database.googleCopyQueries
                .lastEventChange()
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
                database.googleCalendarQueries.deleteAllEvents()
                database.googleCalendarQueries.deleteAllCalendars()
            }
            settings.put(KEY_ACCOUNT, "")
            _status.update { CalendarStatus(available = tokens.available) }
        }
    }

    private suspend fun runOnce() {
        if (_status.value.email == null) return
        mutex.withLock {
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

    private fun fail(error: Exception) {
        val problem =
            when (error) {
                is CloudException.Offline -> SyncProblem.OFFLINE
                is CloudException.QuotaExceeded -> SyncProblem.QUOTA
                is CloudException.SignedOut -> SyncProblem.SIGNED_OUT
                is CloudException.Server -> SyncProblem.SERVER
                else -> SyncProblem.LOCAL
            }
        _status.update { it.copy(running = false, problem = problem) }
        if (problem == SyncProblem.SIGNED_OUT) return
        failures++
        val wait = (BASE_RETRY_MS shl (failures - 1).coerceAtMost(MAX_SHIFT)).coerceAtMost(MAX_RETRY_MS)
        retryJob?.cancel()
        retryJob =
            scope.launch {
                delay(wait)
                request()
            }
    }

    private companion object {
        const val TAG = "Calendar"
        const val KEY_ACCOUNT = "google_calendar.account"
        const val CHANGE_DEBOUNCE_MS = 3_000L
        const val PERIOD_MS = 10 * 60 * 1000L
        const val BASE_RETRY_MS = 60_000L
        const val MAX_RETRY_MS = 30 * 60 * 1000L
        const val MAX_SHIFT = 5
    }
}
