package it.matteopinna.myroutines.sync.calendar

import it.matteopinna.myroutines.core.logging.Logger
import it.matteopinna.myroutines.core.storage.KeyValueStore
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import it.matteopinna.myroutines.sync.auth.SessionTokens
import it.matteopinna.myroutines.sync.engine.SyncProblem
import it.matteopinna.myroutines.sync.remote.CloudException
import it.matteopinna.myroutines.sync.remote.DisabledRealtimeSyncSignal
import it.matteopinna.myroutines.sync.remote.GoogleWriterExecution
import it.matteopinna.myroutines.sync.remote.GoogleWriterGate
import it.matteopinna.myroutines.sync.remote.RealtimeSyncSignal
import it.matteopinna.myroutines.sync.remote.WriterLeaseLostFailure
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.channels.Channel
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
    private val writerGate: GoogleWriterGate? = null,
    private val presence: CopyPresence? = null,
    private val publishAfterGoogle: suspend () -> Unit = {},
) {
    private val requests = Channel<Unit>(Channel.CONFLATED)
    private val mutex = Mutex()
    private var started = false
    private val _status = MutableStateFlow(CalendarStatus(available = tokens.available))
    private val recovery =
        CalendarSyncRecovery(scope, logger, auth, deviceId, realtime, placeImport, _status, ::request)
    private val writerExecution = GoogleWriterExecution(writerGate, logger, publishAfterGoogle)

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

    /** Runs immediately after the app's cloud sync has published local edits. */
    suspend fun syncImmediately(): SyncProblem? {
        if (!tokens.available) return null
        if (_status.value.email == null) {
            val email = settings.observe(KEY_ACCOUNT).first()?.takeIf { it.isNotBlank() } ?: return null
            _status.update { if (it.email == null) it.copy(email = email) else it }
        }
        return runOnce()
    }

    /** Runs the platform's consent screen, then the first download. */
    suspend fun connect(consent: CalendarConsent) {
        consent.grant()
        val email = sync.accountEmail().orEmpty()
        settings.put(KEY_ACCOUNT, email)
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
            runPass()
        }
    }

    private suspend fun runPass(): SyncProblem? {
        _status.update { it.copy(running = true) }
        var claim: GoogleWriterGate.Claim? = null // Claimed inside the try: offline it must not escape the loop.
        var releaseClaim = true
        return try {
            claim = claimWriter() ?: return null
            val report =
                writerExecution.run(claim, { releaseClaim = false }) { distributed ->
                    sync.run(distributedWriter = distributed)
                }
            recovery.succeeded()
            if (report.copyRefusals.isNotEmpty()) {
                logger.warn(TAG, "Google refused ${report.copyRefused} copies: ${report.copyRefusals.joinToString()}")
            }
            _status.update {
                it.copy(
                    running = false,
                    problem = null,
                    lastSuccessAt = clock.now().toEpochMilliseconds(),
                    lastReport = report,
                )
            }
            if ((report.uploaded + report.downloaded) > 0) recovery.signalOtherDevices()
            recovery.importPlaces()
            null
        } catch (error: WriterLeaseLostFailure) {
            logger.warn(TAG, "Calendar writer lease was lost; will retry: ${error.message}")
            _status.update { it.copy(running = false) }
            recovery.scheduleWriterRetry()
            null
        } catch (error: CancellationException) {
            throw error
        } catch (error: CloudException) {
            logger.warn(TAG, "Calendar sync failed: ${error.message}")
            recovery.fail(error)
        } catch (
            @Suppress("TooGenericExceptionCaught") error: Exception,
        ) {
            logger.error(TAG, "Calendar sync failed", error)
            recovery.fail(error)
        } finally {
            writerGate?.finish(claim, releaseClaim, logger)
        }
    }

    private suspend fun claimWriter(): GoogleWriterGate.Claim? {
        val attempt =
            writerGate?.attempt(GoogleWriterGate.CALENDAR, presence?.isExcluded(deviceId()) == true)
                ?: GoogleWriterGate.Attempt.Ready(GoogleWriterGate.Claim.LocalOnly)
        return when (attempt) {
            is GoogleWriterGate.Attempt.Ready -> {
                attempt.claim
            }

            GoogleWriterGate.Attempt.Excluded -> {
                _status.update { it.copy(running = false) }
                null
            }

            GoogleWriterGate.Attempt.Waiting -> {
                _status.update { it.copy(running = false) }
                recovery.scheduleWriterRetry()
                null
            }
        }
    }

    private companion object {
        const val TAG = "Calendar"
        const val KEY_ACCOUNT = "google_calendar.account"
        const val FRESH_MS = 60_000L
    }
}
