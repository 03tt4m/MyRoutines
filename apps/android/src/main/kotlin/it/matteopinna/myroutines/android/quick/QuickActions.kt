package it.matteopinna.myroutines.android.quick

import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.core.id.IdGenerator
import it.matteopinna.myroutines.core.logging.Logger
import it.matteopinna.myroutines.core.storage.KeyValueStore
import it.matteopinna.myroutines.feature.tasks.domain.InboxRepository
import it.matteopinna.myroutines.feature.tasks.domain.InboxSource
import it.matteopinna.myroutines.feature.tasks.domain.TaskRepository
import it.matteopinna.myroutines.feature.tasks.domain.TaskState
import it.matteopinna.myroutines.feature.timer.domain.PresetRepository
import it.matteopinna.myroutines.feature.timer.domain.TimerKind
import it.matteopinna.myroutines.feature.timer.domain.TimerPreset
import it.matteopinna.myroutines.feature.timer.domain.TimerRepository
import it.matteopinna.myroutines.feature.timer.domain.TimerRequest
import it.matteopinna.myroutines.feature.timer.domain.TimerSession
import it.matteopinna.myroutines.feature.timer.domain.lastUsedFirst
import it.matteopinna.myroutines.feature.timer.presentation.KEY_LAST_PRESET
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * What widgets, tiles and shortcuts can do without opening the app. Everything goes through the same
 * repositories as the screens, so each action is saved locally and queued for sync like any other.
 */
class QuickActions(
    private val timer: TimerRepository,
    private val presets: PresetRepository,
    private val settings: KeyValueStore,
    private val inbox: InboxRepository,
    private val tasks: TaskRepository,
    private val ids: IdGenerator,
    logger: Logger,
) {
    fun observeActiveTimer(): Flow<TimerSession?> = timer.observeActive()

    /** Presets for tiles and shortcuts: the one used last first, at most [limit]. */
    fun observePresets(limit: Int): Flow<List<TimerPreset>> =
        combine(presets.observeAll(), settings.observe(KEY_LAST_PRESET)) { all, lastId ->
            all.lastUsedFirst(lastId, limit)
        }

    /** Outlives the activity or receiver that asks: a share sheet closes before the write finishes. */
    private val scope =
        CoroutineScope(
            SupervisorJob() + Dispatchers.Default +
                // A tap on a widget or a tile must never take the app down: the failure goes to the log.
                CoroutineExceptionHandler { _, error -> logger.error(LOG_TAG, "Quick action failed", error) },
        )

    fun launch(block: suspend QuickActions.() -> Unit) {
        scope.launch { block() }
    }

    /** Nothing running: starts a stopwatch. Running: pauses it. Paused: resumes it. */
    suspend fun toggleTimer(): Outcome<*> {
        val active = timer.observeActive().first()
        return when {
            active == null -> timer.start(TimerRequest(TimerKind.STOPWATCH, title = "", taskId = null, target = null))
            active.isPaused -> timer.resume(active.id)
            else -> timer.pause(active.id)
        }
    }

    suspend fun finishTimer(): Outcome<*> {
        val active = timer.observeActive().first() ?: return Outcome.Success(Unit)
        return timer.finish(active.id)
    }

    /** Starts a Pomodoro with [presetId], or with the preset used last when it is null. */
    suspend fun startFocus(presetId: String? = null): Outcome<*> {
        val preset = presets.get(presetId ?: settings.observe(KEY_LAST_PRESET).first())
        val request =
            TimerRequest(
                kind = TimerKind.POMODORO_WORK,
                title = "",
                taskId = null,
                target = preset.settings.work,
                seriesId = ids.newId(),
                cycle = 1,
                presetId = preset.id,
                autoEnd = preset.autoStartBreak,
            )
        val outcome = timer.start(request)
        if (outcome is Outcome.Success) settings.put(KEY_LAST_PRESET, preset.id)
        return outcome
    }

    suspend fun capture(text: String, source: InboxSource = InboxSource.QUICK_CAPTURE): Outcome<*> =
        inbox.capture(
            text,
            source,
        )

    suspend fun completeTask(id: String): Outcome<*> = tasks.setState(id, TaskState.COMPLETED)

    private companion object {
        const val LOG_TAG = "QuickActions"
    }
}
