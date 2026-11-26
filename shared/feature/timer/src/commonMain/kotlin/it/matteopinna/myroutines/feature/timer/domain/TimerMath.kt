package it.matteopinna.myroutines.feature.timer.domain

import kotlin.time.Duration
import kotlin.time.Instant

/** Pure time arithmetic over timer events, so it can be tested without clocks or databases. */
object TimerMath {
    /** Time spent running: the sum of every START/RESUME → PAUSE/END interval, the open one up to [now]. */
    fun runningTime(events: List<TimerEvent>, now: Instant): Duration {
        var total = Duration.ZERO
        forEachInterval(events, now) { from, to -> total += (to - from).coerceAtLeast(Duration.ZERO) }
        return total
    }

    /**
     * The instant at which running time reaches [target]. For a timer still running this is a projection
     * and may be in the future; null if the timer is paused before reaching it.
     */
    fun instantReaching(events: List<TimerEvent>, target: Duration): Instant? {
        var total = Duration.ZERO
        var runningSince: Instant? = null
        for (event in events) {
            when (event.kind) {
                TimerEventKind.START, TimerEventKind.RESUME -> {
                    if (runningSince == null) runningSince = event.at
                }

                TimerEventKind.PAUSE, TimerEventKind.END -> {
                    val since = runningSince ?: continue
                    val length = (event.at - since).coerceAtLeast(Duration.ZERO)
                    if (total + length >= target) return since + (target - total)
                    total += length
                    runningSince = null
                }
            }
        }
        return runningSince?.let { it + (target - total) }
    }

    private inline fun forEachInterval(
        events: List<TimerEvent>,
        now: Instant,
        action: (from: Instant, to: Instant) -> Unit,
    ) {
        var runningSince: Instant? = null
        for (event in events) {
            when (event.kind) {
                TimerEventKind.START, TimerEventKind.RESUME -> {
                    if (runningSince == null) runningSince = event.at
                }

                TimerEventKind.PAUSE, TimerEventKind.END -> {
                    runningSince?.let { action(it, event.at) }
                    runningSince = null
                }
            }
        }
        runningSince?.let { action(it, now) }
    }
}
