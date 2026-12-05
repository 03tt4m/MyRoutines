package it.matteopinna.myroutines.sync.tasks

import it.matteopinna.myroutines.sync.engine.SyncProblem

data class TasksStatus(
    val available: Boolean,
    /** Google Tasks is connected on this device. */
    val connected: Boolean = false,
    val running: Boolean = false,
    val lastSuccessAt: Long? = null,
    val problem: SyncProblem? = null,
    val lastReport: TasksReport? = null,
)
