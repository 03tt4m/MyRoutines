package it.matteopinna.myroutines.feature.routines.data

import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Instant

internal class SignalsFakeClock(
    var current: Instant,
) : Clock {
    override fun now(): Instant = current

    fun advance(by: Duration) {
        current += by
    }
}
