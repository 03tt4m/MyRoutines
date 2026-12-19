package it.matteopinna.myroutines.sync.engine

import it.matteopinna.myroutines.sync.auth.Account
import kotlinx.coroutines.flow.first

enum class SyncProblem { OFFLINE, QUOTA, SIGNED_OUT, SERVER, LOCAL, CLOUD_RESET }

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

/** Data here can be acted on as the cloud has it: no cloud, no account, or a pass that worked in this process. */
val SyncStatus.cloudChecked: Boolean get() = !configured || account == null || lastReport != null

/**
 * Waits for [cloudChecked]. What deletes for good on the strength of local data (the Trash retention) runs only
 * then, so a device left behind does not purge what another one restored meanwhile (ADR 0014, E-A1-2).
 */
suspend fun SyncCoordinator.awaitCloudChecked() {
    status.first { it.cloudChecked }
}
