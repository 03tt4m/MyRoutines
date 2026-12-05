package it.matteopinna.myroutines.feature.timer.data

import kotlin.time.Duration.Companion.seconds

internal const val STATE_RUNNING = "RUNNING"
internal const val STATE_PAUSED = "PAUSED"
internal const val STATE_ENDED = "ENDED"
internal const val OUTCOME_COMPLETED = "COMPLETED"
internal const val OUTCOME_PARTIAL = "PARTIAL"
internal const val OUTCOME_DISCARDED = "DISCARDED"

/** Shorter runs are taps by mistake: they end the timer but do not go to the ledger. */
internal val MIN_LOGGED = 1.seconds
