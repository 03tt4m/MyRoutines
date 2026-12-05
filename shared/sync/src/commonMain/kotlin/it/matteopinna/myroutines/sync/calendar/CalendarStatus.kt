package it.matteopinna.myroutines.sync.calendar

import it.matteopinna.myroutines.sync.engine.SyncProblem

data class CalendarStatus(
    val available: Boolean,
    /** The connected Google account; null when Calendar is not connected on this device. */
    val email: String? = null,
    val running: Boolean = false,
    val lastSuccessAt: Long? = null,
    val problem: SyncProblem? = null,
    val lastReport: CalendarReport? = null,
)
