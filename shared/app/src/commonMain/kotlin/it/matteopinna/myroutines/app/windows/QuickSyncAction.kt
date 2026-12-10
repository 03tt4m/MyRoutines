package it.matteopinna.myroutines.app.windows

import it.matteopinna.myroutines.sync.engine.SyncCoordinator
import it.matteopinna.myroutines.sync.engine.SyncProblem
import it.matteopinna.myroutines.sync.engine.SyncStatus
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * "Sync now" of the Windows toolbar: one tap asks for a pass and the button says how it ended, so the user does
 * not have to open Settings to know whether the data is in the cloud.
 */
class QuickSyncAction(
    private val coordinator: SyncCoordinator,
    private val scope: CoroutineScope,
) : SyncQuickAction {
    private val mutableStatus = MutableStateFlow(SyncQuickStatus.IDLE)
    override val status: StateFlow<SyncQuickStatus> = mutableStatus.asStateFlow()

    private var watching: Job? = null

    /** Keeps the button in step with the engine (running, last result, problems). */
    fun start(): Job =
        launch {
            coordinator.status.collect(::update)
        }.also { watching = it }

    override fun request() {
        val current = coordinator.status.value
        // Google Calendar and Tasks have their own access: they are read even without the cloud.
        if (!current.configured || current.account == null) coordinator.refreshGoogle()
        when {
            !current.configured -> {
                mutableStatus.value = SyncQuickStatus.LOCAL
            }

            current.account == null -> {
                mutableStatus.value = SyncQuickStatus.SIGNED_OUT
            }

            current.running -> {
                Unit
            }

            else -> {
                mutableStatus.value = SyncQuickStatus.RUNNING
                coordinator.request(manual = true)
            }
        }
    }

    private fun update(status: SyncStatus) {
        mutableStatus.value =
            when {
                status.running -> SyncQuickStatus.RUNNING
                status.problem == SyncProblem.OFFLINE -> SyncQuickStatus.OFFLINE
                status.problem == SyncProblem.QUOTA -> SyncQuickStatus.QUOTA
                status.problem == SyncProblem.SIGNED_OUT -> SyncQuickStatus.SIGNED_OUT
                status.problem == SyncProblem.SERVER -> SyncQuickStatus.SERVER
                status.problem == SyncProblem.LOCAL -> SyncQuickStatus.LOCAL
                status.lastSuccessAt != null -> SyncQuickStatus.DONE
                else -> SyncQuickStatus.IDLE
            }
    }

    private fun launch(block: suspend () -> Unit): Job = scope.launch { block() }
}
