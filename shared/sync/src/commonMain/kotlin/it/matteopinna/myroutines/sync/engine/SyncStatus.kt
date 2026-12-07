package it.matteopinna.myroutines.sync.engine

import it.matteopinna.myroutines.sync.auth.Account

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
