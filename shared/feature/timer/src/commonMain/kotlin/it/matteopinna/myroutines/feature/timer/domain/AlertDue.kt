package it.matteopinna.myroutines.feature.timer.domain

import kotlin.time.Instant

/**
 * Whether an alert due at [at] still has to sound: not when the session was stopped before that moment, nor when a
 * device already sounded it ([alertedAt], synced). The backup device asks this 30 seconds later (E-A8-3).
 */
fun alertStillDue(endedAt: Instant?, alertedAt: Instant?, at: Instant): Boolean =
    (endedAt == null || endedAt >= at) && (alertedAt == null || alertedAt < at)
