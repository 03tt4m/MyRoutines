package it.matteopinna.myroutines.feature.timer.data

import it.matteopinna.myroutines.feature.timer.domain.PomodoroSettings
import it.matteopinna.myroutines.feature.timer.domain.TimerKind

/** Fallback title for an unnamed session, kept in Italian like the rest of the stored user text. */
internal fun TimerKind.defaultTitle(): String =
    when (this) {
        TimerKind.STOPWATCH -> "Cronometro"
        TimerKind.COUNTDOWN -> "Countdown"
        TimerKind.POMODORO_WORK -> "Pomodoro"
        TimerKind.POMODORO_BREAK -> "Pausa"
        TimerKind.POMODORO_LONG_BREAK -> "Pausa lunga"
        TimerKind.INTERVALS -> "Intervalli"
        TimerKind.PROGRESSIVE -> "Progressivo"
    }

/** Synchronous preset lookup for use inside transactions. */
internal fun interface PresetLookup {
    fun settingsFor(presetId: String?): PomodoroSettings
}
