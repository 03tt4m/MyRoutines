package it.matteopinna.myroutines.sync.tasks

import it.matteopinna.myroutines.sync.engine.SyncProblem
import it.matteopinna.myroutines.sync.engine.retryDelayMs
import it.matteopinna.myroutines.sync.engine.syncProblemOf
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Retry policy and failure presentation for the Google Tasks coordinator. */
internal class TasksSyncRecovery(
    private val scope: CoroutineScope,
    private val status: MutableStateFlow<TasksStatus>,
    private val request: () -> Unit,
) {
    private var failures = 0
    private var retryJob: Job? = null

    fun succeeded() {
        failures = 0
        retryJob?.cancel()
    }

    fun cancel() {
        retryJob?.cancel()
    }

    fun writerLost() = schedule(RETRY_WRITER_MS)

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
        const val RETRY_WRITER_MS = 10_000L
    }
}
