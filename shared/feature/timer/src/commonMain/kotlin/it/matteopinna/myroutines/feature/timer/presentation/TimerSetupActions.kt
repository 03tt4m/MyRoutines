package it.matteopinna.myroutines.feature.timer.presentation

import it.matteopinna.myroutines.feature.timer.domain.SoundProfile
import it.matteopinna.myroutines.feature.timer.domain.TaskOption
import it.matteopinna.myroutines.feature.timer.domain.TimerPreset
import kotlinx.coroutines.Job

/** The choices the user makes before starting a timer, and the presets to choose from. */
interface TimerSetupActions {
    fun selectMode(mode: TimerMode)

    fun setCountdownMinutes(minutes: Int)

    fun setCountdownSound(sound: SoundProfile)

    fun setTitle(title: String)

    /** Linking a task also names the session after it, unless the user already typed something else. */
    fun selectTask(task: TaskOption?)

    fun selectPreset(preset: TimerPreset)

    fun savePreset(preset: TimerPreset, onSaved: () -> Unit): Job

    fun deletePreset(preset: TimerPreset, onDeleted: () -> Unit): Job
}
