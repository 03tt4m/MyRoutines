package it.matteopinna.myroutines.sync.calendar

import it.matteopinna.myroutines.core.logging.Logger
import it.matteopinna.myroutines.core.storage.KeyValueStore
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import it.matteopinna.myroutines.sync.auth.SessionTokens
import it.matteopinna.myroutines.sync.engine.SyncProblem
import it.matteopinna.myroutines.sync.engine.retryDelayMs
import it.matteopinna.myroutines.sync.engine.syncProblemOf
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
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlin.time.Clock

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
    private val deviceId: () -> String,
    private val realtime: RealtimeSyncSignal = DisabledRealtimeSyncSignal,
    private val placeImport: GooglePlaceImport? = null,
) {
    private val requests = Channel<Unit>(Channel.CONFLATED)
    private val mutex = Mutex()
    private var failures = 0
    private var retryJob: Job? = null
    private var started = false
    private val _status = MutableStateFlow(CalendarStatus(available = tokens.available))

    val status: StateFlow<CalendarStatus> = _status.asStateFlow()

    fun start() {
        if (started || !tokens.available) return
        started = true
        scope.launch {
            val email = settings.observe(KEY_ACCOUNT).first()?.takeIf { it.isNotBlank() }
            _status.update { it.copy(email = email) }
            for (request in requests) runOnce()
        }
        scope.launchCalendarTriggers(database, auth, realtime, deviceId, ::request)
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
                if ((report.uploaded + report.downloaded) > 0) signalOtherDevices()
                importPlaces()
                null
            } catch (error: CancellationException) {
                throw error
            } catch (error: CloudException) {
                logger.warn(TAG, "Calendar sync failed: ${error.message}")
                fail(error)
            } catch (
                @Suppress("TooGenericExceptionCaught") error: Exception,
            ) {
                logger.error(TAG, "Calendar sync failed", error)
                fail(error)
            }
        }
    }

    /** A failure here must not make the calendar look out of date. */
    private suspend fun importPlaces() {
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

    /** Tells the other devices there are changes, so they catch up sooner. */
    private suspend fun signalOtherDevices() {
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

    private fun fail(error: Exception): SyncProblem {
        val problem = syncProblemOf(error)
        _status.update { it.copy(running = false, problem = problem) }
        if (problem == SyncProblem.SIGNED_OUT) return problem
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

    private companion object {
        const val TAG = "Calendar"
        const val KEY_ACCOUNT = "google_calendar.account"
        const val FRESH_MS = 60_000L
    }
}
