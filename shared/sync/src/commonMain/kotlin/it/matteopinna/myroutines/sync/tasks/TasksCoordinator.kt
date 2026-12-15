package it.matteopinna.myroutines.sync.tasks

import it.matteopinna.myroutines.core.logging.Logger
import it.matteopinna.myroutines.core.storage.KeyValueStore
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import it.matteopinna.myroutines.sync.calendar.CopyPresence
import it.matteopinna.myroutines.sync.engine.SyncProblem
import it.matteopinna.myroutines.sync.remote.CloudException
import it.matteopinna.myroutines.sync.remote.GoogleWriterExecution
import it.matteopinna.myroutines.sync.remote.GoogleWriterGate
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
 * When to talk to Google Tasks (ADR 0016): at start, a few seconds after a local change, every ten minutes
 * while the app runs and on demand. Failures back off.
 */
class TasksCoordinator internal constructor(
    private val sync: GoogleTasksSync,
    private val tokens: TasksTokens,
    private val settings: KeyValueStore,
    private val tasksSettings: TasksSettings,
    private val database: MyRoutinesDatabase,
    private val scope: CoroutineScope,
    private val clock: Clock,
    private val logger: Logger,
    private val writerGate: GoogleWriterGate? = null,
    private val presence: CopyPresence? = null,
    private val deviceId: () -> String = { "" },
    private val publishAfterGoogle: suspend () -> Unit = {},
) {
    private val requests = Channel<Unit>(Channel.CONFLATED)
    private val mutex = Mutex()
    private var started = false
    private val _status = MutableStateFlow(TasksStatus(available = tokens.available))
    private val writerExecution = GoogleWriterExecution(writerGate, logger, publishAfterGoogle)
    private val recovery = TasksSyncRecovery(scope, _status, ::request)

    val status: StateFlow<TasksStatus> = _status.asStateFlow()
    val automaticWriters: Boolean get() = writerGate?.shared == true

    fun start() {
        if (started || !tokens.available) return
        started = true
        scope.launch {
            readConnection()
            for (request in requests) runOnce()
        }
        scope.launchTasksTriggers(database, tasksSettings, ::request)
    }

    fun request() {
        requests.trySend(Unit)
    }

    /** One pass for a background job, also before [start] has read the connection. */
    suspend fun syncOnce(): SyncProblem? {
        if (!tokens.available) return null
        readConnection()
        return runOnce(skipIfFresh = true)
    }

    /** Runs immediately after the app's cloud sync has published local edits. */
    suspend fun syncImmediately(): SyncProblem? {
        if (!tokens.available) return null
        readConnection()
        return runOnce()
    }

    /** Runs the platform's consent screen; the first device to connect becomes the one that syncs. */
    suspend fun connect(consent: TasksConsent) {
        consent.grant()
        settings.put(KEY_CONNECTED, CONNECTED)
        if (writerGate?.shared != true) tasksSettings.claimIfFree()
        recovery.succeeded()
        _status.update { it.copy(connected = true, problem = null) }
        if (!started) start()
        request()
    }

    /** Moves the syncing to this device. */
    suspend fun takeOver() {
        tasksSettings.claim()
        request()
    }

    /** Revokes access and drops this device's cache. Tasks, links and list choices stay. */
    suspend fun disconnect() {
        mutex.withLock {
            runCatching { tokens.revoke() }.onFailure { logger.warn(TAG, "Revoke failed: ${it.message}") }
            database.transaction {
                database.googleTasksQueries.deleteAllLists()
                database.googleTasksQueries.deleteAllPending()
            }
            tasksSettings.release()
            settings.put(KEY_CONNECTED, "")
            recovery.cancel()
            _status.update { TasksStatus(available = tokens.available) }
        }
    }

    /** Runs [block] while no pass is running, for choices made in the settings. */
    suspend fun <T> exclusively(block: suspend () -> T): T = mutex.withLock { block() }

    private suspend fun readConnection() {
        if (_status.value.connected) return
        if (settings.observe(KEY_CONNECTED).first() == CONNECTED) _status.update { it.copy(connected = true) }
    }

    private suspend fun runOnce(skipIfFresh: Boolean = false): SyncProblem? =
        mutex.withLock {
            if (!_status.value.connected) return@withLock null
            val last = _status.value.lastSuccessAt
            if (skipIfFresh && last != null && clock.now().toEpochMilliseconds() - last < FRESH_MS) {
                return@withLock null
            }
            runPass()
        }

    private suspend fun runPass(): SyncProblem? {
        _status.update { it.copy(running = true) }
        // Claiming the writer already talks to the cloud: offline it must fail here, not escape the loop.
        var claim: GoogleWriterGate.Claim? = null
        var releaseClaim = true
        return try {
            claim = claimWriter() ?: return null
            val report =
                writerExecution.run(claim, { releaseClaim = false }) { distributed ->
                    sync.run(distributedWriter = distributed)
                }
            recovery.succeeded()
            val now = clock.now().toEpochMilliseconds()
            _status.update { it.copy(running = false, problem = null, lastSuccessAt = now, lastReport = report) }
            null
        } catch (error: WriterLeaseLostFailure) {
            logger.warn(TAG, "Google Tasks writer lease was lost; will retry: ${error.message}")
            _status.update { it.copy(running = false) }
            recovery.writerLost()
            null
        } catch (error: CancellationException) {
            throw error
        } catch (error: CloudException) {
            logger.warn(TAG, "Google Tasks sync failed: ${error.message}")
            recovery.fail(error)
        } catch (
            @Suppress("TooGenericExceptionCaught") error: Exception,
        ) {
            logger.error(TAG, "Google Tasks sync failed", error)
            recovery.fail(error)
        } finally {
            writerGate?.finish(claim, releaseClaim, logger)
        }
    }

    private suspend fun claimWriter(): GoogleWriterGate.Claim? {
        presence?.announceTasks(ready = tokens.available, now = clock.now().toEpochMilliseconds())
        val attempt =
            writerGate?.attempt(GoogleWriterGate.TASKS, presence?.isExcluded(deviceId()) == true)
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
                recovery.writerLost()
                null
            }
        }
    }

    private companion object {
        const val TAG = "GoogleTasks"
        const val KEY_CONNECTED = "google_tasks.connected"
        const val CONNECTED = "1"
        const val FRESH_MS = 60_000L
    }
}
