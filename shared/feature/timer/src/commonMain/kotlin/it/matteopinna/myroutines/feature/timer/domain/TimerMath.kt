package it.matteopinna.myroutines.feature.timer.domain

import kotlin.time.Duration
import kotlin.time.Instant

/** Pure time arithmetic over timer events, so it can be tested without clocks or databases. */
object TimerMath {
    /**
     * The commands that count (ADR 0009): everything up to the first END. Commands after it, from a
     * device that had not seen the end yet, stay in the history but change nothing.
     */
    fun effective(events: List<TimerEvent>): List<TimerEvent> {
        val end = events.indexOfFirst { it.kind == TimerEventKind.END }
        return if (end < 0) events else events.subList(0, end + 1)
    }

    /** Whether the last command that counts left the timer paused. A duplicate PAUSE or RESUME changes nothing. */
    fun isPaused(events: List<TimerEvent>): Boolean {
        var paused = false
        for (event in effective(events)) {
            when (event.kind) {
                TimerEventKind.START, TimerEventKind.RESUME -> paused = false
                TimerEventKind.PAUSE -> paused = true
                TimerEventKind.END -> return false
            }
        }
        return paused
    }

    /** The instant of the end that counts: the first END, whichever device sent it. */
    fun endAt(events: List<TimerEvent>): Instant? = events.firstOrNull { it.kind == TimerEventKind.END }?.at

    /** Time spent running: the sum of every START/RESUME → PAUSE/END interval, the open one up to [now]. */
    fun runningTime(events: List<TimerEvent>, now: Instant): Duration {
        var total = Duration.ZERO
        forEachInterval(effective(events), now) { from, to -> total += (to - from).coerceAtLeast(Duration.ZERO) }
        return total
    }

    /**
     * The instant at which running time reaches [target]. For a timer still running this is a projection
     * and may be in the future; null if the timer is paused before reaching it.
     */
    fun instantReaching(events: List<TimerEvent>, target: Duration): Instant? {
        var total = Duration.ZERO
        var runningSince: Instant? = null
        for (event in effective(events)) {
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
