package it.matteopinna.myroutines.sync.tasks

import it.matteopinna.myroutines.core.logging.Logger
import it.matteopinna.myroutines.core.storage.KeyValueStore
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import it.matteopinna.myroutines.sync.engine.SyncProblem
import it.matteopinna.myroutines.sync.engine.retryDelayMs
import it.matteopinna.myroutines.sync.engine.syncProblemOf
import it.matteopinna.myroutines.sync.remote.CloudException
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
) {
    private val requests = Channel<Unit>(Channel.CONFLATED)
    private val mutex = Mutex()
    private var failures = 0
    private var retryJob: Job? = null
    private var started = false
    private val _status = MutableStateFlow(TasksStatus(available = tokens.available))

    val status: StateFlow<TasksStatus> = _status.asStateFlow()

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

    /** Runs the platform's consent screen; the first device to connect becomes the one that syncs. */
    suspend fun connect(consent: TasksConsent) {
        consent.grant()
        settings.put(KEY_CONNECTED, CONNECTED)
        tasksSettings.claimIfFree()
        failures = 0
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
            retryJob?.cancel()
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
            _status.update { it.copy(running = true) }
            try {
                val report = sync.run()
                failures = 0
                retryJob?.cancel()
                val now = clock.now().toEpochMilliseconds()
                _status.update { it.copy(running = false, problem = null, lastSuccessAt = now, lastReport = report) }
                null
            } catch (error: CancellationException) {
                throw error
            } catch (error: CloudException) {
                logger.warn(TAG, "Google Tasks sync failed: ${error.message}")
                fail(error)
            } catch (
                @Suppress("TooGenericExceptionCaught") error: Exception,
            ) {
                logger.error(TAG, "Google Tasks sync failed", error)
                fail(error)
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
        const val TAG = "GoogleTasks"
        const val KEY_CONNECTED = "google_tasks.connected"
        const val CONNECTED = "1"
        const val FRESH_MS = 60_000L
    }
}
