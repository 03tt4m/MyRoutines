package it.matteopinna.myroutines.feature.tasks.presentation.today

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import it.matteopinna.myroutines.feature.tasks.domain.InboxRepository
import it.matteopinna.myroutines.feature.tasks.domain.Task
import it.matteopinna.myroutines.feature.tasks.domain.TaskRepository
import it.matteopinna.myroutines.feature.tasks.domain.todayAgenda
import it.matteopinna.myroutines.feature.tasks.presentation.common.MessageQueue
import it.matteopinna.myroutines.feature.tasks.presentation.common.localDate
import it.matteopinna.myroutines.feature.tasks.presentation.common.today
import it.matteopinna.myroutines.feature.tasks.presentation.inbox.STOP_TIMEOUT_MS
import it.matteopinna.myroutines.feature.tasks.presentation.tasks.TaskActions
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.datetime.LocalDate
import kotlin.time.Clock

data class TodayUiState(
    val today: LocalDate,
    val agenda: List<Task>,
    val completedToday: Int,
    val inboxCount: Int,
)

class TodayViewModel(
    repository: TaskRepository,
    inbox: InboxRepository,
    private val clock: Clock,
) : ViewModel() {
    private val queue = MessageQueue()
    val messages = queue.messages
    private val actions = TaskActions(repository, queue, viewModelScope)

    val state: StateFlow<TodayUiState?> =
        combine(repository.observeTopLevel(), inbox.observeOpen()) { tasks, captures ->
            val today = clock.today()
            TodayUiState(
                today = today,
                agenda = todayAgenda(tasks, today),
                completedToday = tasks.count { it.isCompleted && it.completedAt?.localDate() == today },
                inboxCount = captures.size,
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), null)

    fun toggleCompleted(task: Task) = actions.toggleCompleted(task)
}
