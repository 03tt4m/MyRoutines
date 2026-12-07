package it.matteopinna.myroutines.feature.timer.presentation

import it.matteopinna.myroutines.feature.timer.domain.NextPomodoro
import it.matteopinna.myroutines.feature.timer.domain.SoundProfile
import it.matteopinna.myroutines.feature.timer.domain.TaskOption
import it.matteopinna.myroutines.feature.timer.domain.TimerPreset
import it.matteopinna.myroutines.feature.timer.domain.TimerSession

const val KEY_LAST_PRESET = "timer.last_preset"

enum class TimerMode { STOPWATCH, COUNTDOWN, POMODORO, INTERVALS }

/** What the user is setting up before pressing "Avvia". */
data class TimerSetup(
    val mode: TimerMode = TimerMode.POMODORO,
    val countdownMinutes: Int = 25,
    val countdownSound: SoundProfile = SoundProfile.STANDARD,
    val title: String = "",
    val task: TaskOption? = null,
    val presetId: String? = null,
)

/** Screen-only state that is not in the database. */
internal data class LocalState(
    val setup: TimerSetup = TimerSetup(),
    val conflict: TaskOption? = null,
    /** Keeps the series open after a break until the user starts the next work or closes it. */
    val dismissedSeries: String? = null,
    val dismissedForgotten: String? = null,
    val summaryId: String? = null,
)

data class TimerUiState(
    val active: TimerSession?,
    val next: NextPomodoro?,
    /** Cycle number the next work session of [next] will have. */
    val nextCycle: Int,
    val setup: TimerSetup,
    val tasks: List<TaskOption>,
    /** A task the user wants to time while another timer is still active. */
    val conflict: TaskOption?,
    val presets: List<TimerPreset>,
    val preset: TimerPreset?,
    /** The user said a long-running timer is fine: do not ask again for this session. */
    val forgottenDismissed: Boolean,
    /** Other sessions still open, after offline starts on two devices (ADR 0009): the user decides about each. */
    val others: List<TimerSession> = emptyList(),
    /** The presets of the chosen mode: Pomodoro ones, or interval and progressive ones. [preset] is one of them. */
    val modePresets: List<TimerPreset> = presets,
) {
    /** The preset of the Pomodoro offered in [next]. */
    val nextPreset: TimerPreset?
        get() =
            presets.firstOrNull { it.id == next?.presetId }
                ?: preset?.takeIf { it.plan == null }
                ?: presets.firstOrNull { it.plan == null }
}
