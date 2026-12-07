package it.matteopinna.myroutines.feature.timer.data

import it.matteopinna.myroutines.core.i18n.AppLanguage
import it.matteopinna.myroutines.feature.timer.domain.PomodoroSettings
import it.matteopinna.myroutines.feature.timer.domain.TimerKind

/** Fallback title for an unnamed session, kept in Italian like the rest of the stored user text. */
internal fun TimerKind.defaultTitle(): String =
    when (this) {
        TimerKind.STOPWATCH -> "Cronometro"
        TimerKind.COUNTDOWN -> "Countdown"
        TimerKind.POMODORO_WORK -> "Pomodoro"
        TimerKind.POMODORO_BREAK -> AppLanguage.current().pick("Pausa", "Break", "Pausa")
        TimerKind.POMODORO_LONG_BREAK -> AppLanguage.current().pick("Pausa lunga", "Long break", "Pausa larga")
        TimerKind.INTERVALS -> AppLanguage.current().pick("Intervalli", "Intervals", "Intervalos")
        TimerKind.PROGRESSIVE -> AppLanguage.current().pick("Progressivo", "Progressive", "Progresivo")
    }

/** Synchronous preset lookup for use inside transactions. */
internal fun interface PresetLookup {
    fun settingsFor(presetId: String?): PomodoroSettings
}
