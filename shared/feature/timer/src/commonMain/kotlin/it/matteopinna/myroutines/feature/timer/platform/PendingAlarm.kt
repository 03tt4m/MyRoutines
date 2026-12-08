package it.matteopinna.myroutines.feature.timer.platform

import kotlin.time.Instant

private const val SLOTS = 2

/**
 * The alarm last handed to the system. The app ends a timer at the very moment its alarm is due, so an
 * alarm whose time has come may still be on its way: cancelling or replacing it would swallow the alert.
 */
data class PendingAlarm(
    val at: Instant,
    val slot: Int,
) {
    fun isDue(now: Instant): Boolean = at <= now

    companion object {
        /** The slot to cancel, or null when the last alarm must be left to ring. */
        fun slotToCancel(last: PendingAlarm?, now: Instant): Int? =
            when {
                last == null -> 0
                last.isDue(now) -> null
                else -> last.slot
            }

        /** A new alarm replaces the last one, unless that one is due: then it takes the other slot. */
        fun slotForNext(last: PendingAlarm?, now: Instant): Int =
            when {
                last == null -> 0
                last.isDue(now) -> (last.slot + 1) % SLOTS
                else -> last.slot
            }
    }
}
