package it.matteopinna.myroutines.feature.tasks.presentation.tasks

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.feature.tasks.domain.Task
import it.matteopinna.myroutines.feature.tasks.domain.TaskDetails
import it.matteopinna.myroutines.feature.tasks.domain.TaskRepository
import it.matteopinna.myroutines.feature.tasks.domain.TaskSection
import it.matteopinna.myroutines.feature.tasks.domain.groupTasks
import it.matteopinna.myroutines.feature.tasks.presentation.common.MessageQueue
import it.matteopinna.myroutines.feature.tasks.presentation.common.today
import it.matteopinna.myroutines.feature.tasks.presentation.inbox.STOP_TIMEOUT_MS
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import kotlin.time.Clock

data class TasksUiState(
    val today: LocalDate,
    val sections: Map<TaskSection, List<Task>>,
) {
    val isEmpty: Boolean get() = sections.isEmpty()
}

class TasksViewModel(
    private val repository: TaskRepository,
    private val clock: Clock,
) : ViewModel() {
    private val queue = MessageQueue()
    val messages = queue.messages
    private val actions = TaskActions(repository, queue, viewModelScope)

    val state: StateFlow<TasksUiState?> =
        repository
            .observeTopLevel()
            .map { tasks ->
                val today = clock.today()
                TasksUiState(today, groupTasks(tasks, today))
            }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), null)

    fun add(title: String, onCreated: (String) -> Unit = {}) {
        if (title.isBlank()) return
        viewModelScope.launch {
            val outcome = repository.create(TaskDetails(title = title))
            if (outcome is Outcome.Success) onCreated(outcome.value) else queue.reportFailure(outcome)
        }
    }

    fun toggleCompleted(task: Task) = actions.toggleCompleted(task)

    fun delete(task: Task) = actions.delete(task)
}
