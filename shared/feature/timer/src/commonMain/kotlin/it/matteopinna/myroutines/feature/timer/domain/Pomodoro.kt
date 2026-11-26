package it.matteopinna.myroutines.feature.timer.domain

import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

/** Pomodoro durations and automatic transitions (spec §6). Defaults follow the spec. */
data class PomodoroSettings(
    val work: Duration = 25.minutes,
    val shortBreak: Duration = 5.minutes,
    val longBreak: Duration = 15.minutes,
    val cyclesBeforeLongBreak: Int = 4,
    /** Work ends at the target and the break starts by itself, instead of running into overtime. */
    val autoStartBreak: Boolean = false,
    /** The next work starts by itself when the break ends. */
    val autoStartWork: Boolean = false,
) {
    /** The break that follows the [completedWork]-th work session of a series. */
    fun breakAfter(completedWork: Int): TimerKind =
        if (completedWork > 0 && completedWork % cyclesBeforeLongBreak == 0) {
            TimerKind.POMODORO_LONG_BREAK
        } else {
            TimerKind.POMODORO_BREAK
        }

    fun breakLength(kind: TimerKind): Duration = if (kind == TimerKind.POMODORO_LONG_BREAK) longBreak else shortBreak

    /** Position inside the current set, 1-based: work 5 of a 4-cycle series shows as 1 of 4. */
    fun cycleInSet(cycle: Int): Int = (cycle - 1) % cyclesBeforeLongBreak + 1
}

/** The work session to offer after a break: the next work waits for the user (spec §6 default). */
data class NextPomodoro(
    val seriesId: String,
    val title: String,
    val taskId: String?,
    val presetId: String? = null,
)

/** A series is still open if its last break ended recently. After that, a new start begins a new series. */
val SERIES_RESUME_WINDOW: Duration = 2.hours

fun nextPomodoro(last: EndedSession?, now: Instant): NextPomodoro? {
    if (last == null || !last.kind.isBreak || last.seriesId == null) return null
    if (now - last.endedAt > SERIES_RESUME_WINDOW) return null
    return NextPomodoro(last.seriesId, last.title, last.taskId, last.presetId)
}
