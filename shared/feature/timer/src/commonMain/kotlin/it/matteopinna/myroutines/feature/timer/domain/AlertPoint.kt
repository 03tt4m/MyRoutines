package it.matteopinna.myroutines.feature.timer.domain

import kotlin.time.Instant

/**
 * A moment the user is alerted: [entering] is the stretch that starts then, or null for the target
 * (the end of a countdown, a work session, a whole plan).
 */
data class AlertPoint(
    val at: Instant,
    val entering: PlanSegment?,
)

/**
 * The alerts still to come while the timer keeps running, in order. Empty when paused: nothing is
 * due until it runs again. Past moments are left out.
 */
fun TimerSession.alertPoints(now: Instant): List<AlertPoint> {
    val plan = plan
    if (plan == null) {
        val at = targetAt()?.takeIf { it > now } ?: return emptyList()
        return listOf(AlertPoint(at, entering = null))
    }
    if (isPaused) return emptyList()
    return plan.ends.mapIndexedNotNull { index, end ->
        val at = TimerMath.instantReaching(events, end)?.takeIf { it > now } ?: return@mapIndexedNotNull null
        AlertPoint(at, entering = plan.segments.getOrNull(index + 1))
    }
}
