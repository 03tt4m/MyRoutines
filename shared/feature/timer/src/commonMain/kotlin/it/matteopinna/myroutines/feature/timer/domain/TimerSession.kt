package it.matteopinna.myroutines.feature.timer.domain

import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours
import kotlin.time.Instant

enum class TimerKind(
    /** Ends by itself when the target is reached (a countdown, a break), unless a preset says otherwise. */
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

    /** Rounds of work and rest of fixed length; ends with the last round (ADR 0027). */
    INTERVALS(endsAtTarget = true, logsActivity = true),

    /** Like [INTERVALS], with each work stretch longer than the one before. */
    PROGRESSIVE(endsAtTarget = true, logsActivity = true),
    ;

    val isBreak: Boolean get() = this == POMODORO_BREAK || this == POMODORO_LONG_BREAK

    val isPlan: Boolean get() = this == INTERVALS || this == PROGRESSIVE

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
    /** Ends by itself at the target: countdowns, breaks, Pomodoro work with automatic break. */
    val autoEnd: Boolean = kind.endsAtTarget,
    /** When it ends by itself, the next Pomodoro phase starts without waiting. */
    val autoNext: Boolean = false,
    val presetId: String? = null,
    val pomodoro: PomodoroSettings = PomodoroSettings(),
    val notes: String = "",
    val interruptions: List<Interruption> = emptyList(),
    /** The device that started it: automatic phases after it are written as if from there (ADR 0009). */
    val deviceId: String = "",
    /** The scheme of an interval or progressive timer; null for every other kind. */
    val plan: IntervalPlan? = null,
    val sound: SoundProfile = SoundProfile.STANDARD,
    /** The device that sounds the alerts; empty means the one that started the timer. */
    val ringerDeviceId: String = "",
) {
    /** True when this device is the one that sounds the alerts (a session with no owner sounds everywhere). */
    fun ringsOn(thisDevice: String): Boolean {
        val ringer = ringerDeviceId.ifBlank { deviceId }
        return ringer.isBlank() || ringer == thisDevice
    }

    fun elapsedAt(now: Instant): Duration = TimerMath.runningTime(events, now)

    /** The stretch of the plan [now] falls in, for interval and progressive timers. */
    fun planPositionAt(now: Instant): PlanPosition? = plan?.positionAt(elapsedAt(now))

    /**
     * Negative once the target is passed: that is overtime. For a plan it is the time left in the
     * current stretch, never negative.
     */
    fun remainingAt(now: Instant): Duration? =
        planPositionAt(now)?.remaining ?: target?.let { it - elapsedAt(now) }

    /** When a self-ending timer reaches its target, if it is running. May be in the future. */
    fun targetReachedAt(): Instant? = if (autoEnd) targetAt() else null

    /** When the target is (or was) reached while running: the moment to alert the user. Null when paused. */
    fun targetAt(): Instant? = if (target != null && !isPaused) TimerMath.instantReaching(events, target) else null

    /** The interruption the user is explaining for the current pause, if any. */
    val openInterruption: Interruption? get() = interruptions.lastOrNull { it.endedAt == null }

    /** The instant the current pause started, if paused. */
    val pausedSince: Instant? get() = if (isPaused) events.lastOrNull { it.kind == TimerEventKind.PAUSE }?.at else null

    /** The last recorded command: a retroactive end cannot go before it. */
    val lastEventAt: Instant get() = events.maxOfOrNull { it.at } ?: startedAt

    /**
     * A timer that was probably left on (spec §21 forgotten timer). Only a hint for the user:
     * the app never changes the time by itself.
     */
    fun looksForgotten(now: Instant): Boolean {
        val pausedFor = pausedSince?.let { now - it }
        val target = target
        return when {
            pausedFor != null -> pausedFor > FORGOTTEN_PAUSE
            autoEnd -> false
            target != null -> elapsedAt(now) - target > FORGOTTEN_OVERTIME
            else -> elapsedAt(now) > FORGOTTEN_RUNNING
        }
    }

    companion object {
        val FORGOTTEN_PAUSE: Duration = 8.hours
        val FORGOTTEN_OVERTIME: Duration = 1.hours
        val FORGOTTEN_RUNNING: Duration = 4.hours
    }
}

enum class InterruptionCategory { PEOPLE, PHONE, NOTIFICATIONS, PERSONAL, OTHER }

data class Interruption(
    val id: String,
    val category: InterruptionCategory,
    val reason: String?,
    val startedAt: Instant,
    val endedAt: Instant?,
)

/** The last ended session, used to offer the next Pomodoro after a break. */
data class EndedSession(
    val kind: TimerKind,
    val title: String,
    val taskId: String?,
    val seriesId: String?,
    val endedAt: Instant,
    val presetId: String? = null,
)

data class TimerRequest(
    val kind: TimerKind,
    val title: String,
    val taskId: String?,
    val target: Duration?,
    val seriesId: String? = null,
    val cycle: Int? = null,
    val presetId: String? = null,
    val autoEnd: Boolean = kind.endsAtTarget,
    val autoNext: Boolean = false,
    val plan: IntervalPlan? = null,
    val sound: SoundProfile = SoundProfile.STANDARD,
)
