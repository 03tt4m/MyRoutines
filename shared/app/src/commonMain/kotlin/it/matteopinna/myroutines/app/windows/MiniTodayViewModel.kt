package it.matteopinna.myroutines.app.windows

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.core.time.ZoneProvider
import it.matteopinna.myroutines.core.time.today
import it.matteopinna.myroutines.feature.tasks.domain.Task
import it.matteopinna.myroutines.feature.tasks.domain.TaskRepository
import it.matteopinna.myroutines.feature.tasks.domain.TaskState
import it.matteopinna.myroutines.feature.tasks.domain.todayAgenda
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlin.time.Clock

private const val STOP_TIMEOUT_MS = 5_000L

/** Today's tasks for the mini window, as the Today widget shows them on Android. */
class MiniTodayViewModel(
    private val tasks: TaskRepository,
    clock: Clock,
    zones: ZoneProvider,
) : ViewModel() {
    /** Null until the first read. */
    val agenda: StateFlow<List<Task>?> =
        tasks
            .observeTopLevel()
            .map { todayAgenda(it, clock.today(zones.current())) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), null)

    private val mutableFailed = MutableStateFlow(false)

    /** The last completion was refused. */
    val failed: StateFlow<Boolean> = mutableFailed

    fun complete(id: String) {
        viewModelScope.launch {
            mutableFailed.value = tasks.setState(id, TaskState.COMPLETED) is Outcome.Failure
        }
    }
}
