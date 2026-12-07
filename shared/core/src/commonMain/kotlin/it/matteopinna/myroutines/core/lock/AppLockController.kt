package it.matteopinna.myroutines.core.lock

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

/**
 * Whether this run of the app has been unlocked. It starts locked; leaving the app for at least [delay] locks it
 * again. Meaningful only while the lock is enabled. Wall clock time, because the monotonic one stops in deep sleep.
 */
class AppLockController(
    private val clock: Clock,
) {
    private val state = MutableStateFlow(false)
    val unlocked: StateFlow<Boolean> = state

    var delay: Duration = AppLockSettings.DEFAULT_DELAY_MINUTES.minutes

    private var leftAt: Instant? = null

    fun unlock() {
        leftAt = null
        state.value = true
    }

    /** The app went out of sight. The first moment counts if called twice. */
    fun left() {
        if (leftAt == null) leftAt = clock.now()
    }

    fun returned() {
        lockIfExpired()
        leftAt = null
    }

    /** Locks when the absence is already long enough, without ending it. */
    fun lockIfExpired() {
        val since = leftAt ?: return
        val away = clock.now() - since
        // A clock moved back would hide the real absence, so it locks too.
        if (away >= delay || away.isNegative()) state.value = false
    }
}
