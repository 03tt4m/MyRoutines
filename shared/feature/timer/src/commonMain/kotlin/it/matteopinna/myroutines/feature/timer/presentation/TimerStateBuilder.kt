package it.matteopinna.myroutines.feature.timer.presentation

import it.matteopinna.myroutines.feature.timer.domain.EndedSession
import it.matteopinna.myroutines.feature.timer.domain.TaskOption
import it.matteopinna.myroutines.feature.timer.domain.TimerPreset
import it.matteopinna.myroutines.feature.timer.domain.TimerSession
import it.matteopinna.myroutines.feature.timer.domain.nextPomodoro
import kotlin.time.Instant

/** The timer page from the stored sessions, presets and what is only in memory. */
internal suspend fun buildTimerState(
    active: TimerSession?,
    others: List<TimerSession>,
    last: EndedSession?,
    openTasks: List<TaskOption>,
    allPresets: List<TimerPreset>,
    lastPresetId: String?,
    ui: LocalState,
    now: Instant,
    workCount: suspend (String) -> Int,
): TimerUiState {
    val next =
        nextPomodoro(last, now)?.takeIf { it.seriesId != ui.dismissedSeries && active == null }
    val chosenId = ui.setup.presetId ?: lastPresetId
    val inMode = allPresets.filter { (it.plan != null) == (ui.setup.mode == TimerMode.INTERVALS) }
    return TimerUiState(
        active = active,
        next = next,
        nextCycle = next?.let { workCount(it.seriesId) + 1 } ?: 1,
        setup = ui.setup,
        tasks = openTasks,
        conflict = ui.conflict,
        presets = allPresets,
        preset = inMode.firstOrNull { it.id == chosenId } ?: inMode.firstOrNull(),
        forgottenDismissed = active != null && active.id == ui.dismissedForgotten,
        others = others,
        modePresets = inMode,
    )
}
