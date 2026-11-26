package it.matteopinna.myroutines.feature.timer.domain

import kotlin.time.Duration
import kotlin.time.Instant

enum class TimerKind(
    /** Ends by itself when the target is reached (a countdown, a break). */
    val endsAtTarget: Boolean,
    /** Productive time that goes to the Activity Ledger. Breaks do not. */
    val logsActivity: Boolean,
) {
    STOPWATCH(endsAtTarget = false, logsActivity = true),
    COUNTDOWN(endsAtTarget = true, logsActivity = true),

    /** Reaches the target and keeps counting (overtime) until the break is started. */
    POMODORO_WORK(endsAtTarget = false, logsActivity = true),
    POMODORO_BREAK(endsAtTarget = true, logsActivity = false),
    POMODORO_LONG_BREAK(endsAtTarget = true, logsActivity = false),
    ;

    val isBreak: Boolean get() = this == POMODORO_BREAK || this == POMODORO_LONG_BREAK

    companion object {
        fun fromStorage(value: String): TimerKind = entries.firstOrNull { it.name == value } ?: STOPWATCH
    }
}

enum class TimerEventKind { START, PAUSE, RESUME, END }

data class TimerEvent(
    val kind: TimerEventKind,
    val at: Instant,
)

/** A timer that has not ended yet. Its times are always computed from [events], never counted. */
data class TimerSession(
    val id: String,
    val kind: TimerKind,
    val title: String,
    val taskId: String?,
    val target: Duration?,
    val seriesId: String?,
    val cycle: Int?,
    val isPaused: Boolean,
    val startedAt: Instant,
    val events: List<TimerEvent>,
) {
    fun elapsedAt(now: Instant): Duration = TimerMath.runningTime(events, now)

    /** Negative once the target is passed: that is overtime. */
    fun remainingAt(now: Instant): Duration? = target?.let { it - elapsedAt(now) }

    /** When a self-ending timer reaches its target, if it is running. May be in the future. */
    fun targetReachedAt(): Instant? = if (kind.endsAtTarget) targetAt() else null

    /** When the target is (or was) reached while running: the moment to alert the user. Null when paused. */
    fun targetAt(): Instant? = if (target != null && !isPaused) TimerMath.instantReaching(events, target) else null
}

/** The last ended session, used to offer the next Pomodoro after a break. */
data class EndedSession(
    val kind: TimerKind,
    val title: String,
    val taskId: String?,
    val seriesId: String?,
    val endedAt: Instant,
)

data class TimerRequest(
    val kind: TimerKind,
    val title: String,
    val taskId: String?,
    val target: Duration?,
    val seriesId: String? = null,
    val cycle: Int? = null,
)
