package it.matteopinna.myroutines.feature.timer.presentation

import it.matteopinna.myroutines.core.error.AppError
import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.core.storage.KeyValueStore
import it.matteopinna.myroutines.designsystem.component.MessageQueue
import it.matteopinna.myroutines.designsystem.component.UserMessage
import it.matteopinna.myroutines.feature.timer.domain.PresetRepository
import it.matteopinna.myroutines.feature.timer.domain.SoundProfile
import it.matteopinna.myroutines.feature.timer.domain.TaskOption
import it.matteopinna.myroutines.feature.timer.domain.TimerPreset
import it.matteopinna.myroutines.feature.timer.resources.Res
import it.matteopinna.myroutines.feature.timer.resources.preset_keep_one
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.minutes

/** The choices made before starting a timer: mode, length, title, task and Pomodoro preset. */
internal class TimerSetupEdits(
    private val presets: PresetRepository,
    private val settings: KeyValueStore,
    private val local: MutableStateFlow<LocalState>,
    private val queue: MessageQueue,
    private val scope: CoroutineScope,
) : TimerSetupActions {
    fun update(transform: (TimerSetup) -> TimerSetup) = local.update { it.copy(setup = transform(it.setup)) }

    override fun selectMode(mode: TimerMode) = update { it.copy(mode = mode) }

    override fun setCountdownMinutes(minutes: Int) =
        update { it.copy(countdownMinutes = minutes.coerceIn(MIN_COUNTDOWN_MINUTES, MAX_COUNTDOWN_MINUTES)) }

    override fun setCountdownSound(sound: SoundProfile) = update { it.copy(countdownSound = sound) }

    override fun setTitle(title: String) = update { it.copy(title = title) }

    override fun selectTask(task: TaskOption?) =
        update { current ->
            val keepTitle = current.title.isNotBlank() && current.title != current.task?.title
            current.copy(task = task, title = if (keepTitle) current.title else task?.title.orEmpty())
        }

    override fun selectPreset(preset: TimerPreset) {
        update { it.copy(presetId = preset.id) }
        scope.launch { settings.put(KEY_LAST_PRESET, preset.id) }
    }

    override fun savePreset(preset: TimerPreset, onSaved: () -> Unit): Job =
        scope.launch {
            when (val outcome = presets.save(preset)) {
                is Outcome.Success -> {
                    onSaved()
                    selectPreset(preset.copy(id = outcome.value))
                }

                is Outcome.Failure -> {
                    queue.reportFailure(outcome)
                }
            }
        }

    override fun deletePreset(preset: TimerPreset, onDeleted: () -> Unit): Job =
        scope.launch {
            val outcome = presets.delete(preset.id)
            when {
                outcome is Outcome.Success -> {
                    onDeleted()
                    update { it.copy(presetId = null) }
                }

                outcome is Outcome.Failure && outcome.error is AppError.Conflict -> {
                    queue.send(UserMessage(Res.string.preset_keep_one))
                }

                else -> {
                    queue.reportFailure(outcome)
                }
            }
        }

    private companion object {
        const val MIN_COUNTDOWN_MINUTES = 1
        const val MAX_COUNTDOWN_MINUTES = 600
    }
}
