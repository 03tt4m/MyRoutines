package it.matteopinna.myroutines.feature.tasks.presentation.tasks

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.core.time.today
import it.matteopinna.myroutines.designsystem.component.MessageQueue
import it.matteopinna.myroutines.feature.tasks.domain.DependencyRepository
import it.matteopinna.myroutines.feature.tasks.domain.Label
import it.matteopinna.myroutines.feature.tasks.domain.LabelRepository
import it.matteopinna.myroutines.feature.tasks.domain.Project
import it.matteopinna.myroutines.feature.tasks.domain.ProjectRepository
import it.matteopinna.myroutines.feature.tasks.domain.Task
import it.matteopinna.myroutines.feature.tasks.domain.TaskDetails
import it.matteopinna.myroutines.feature.tasks.domain.TaskRepository
import it.matteopinna.myroutines.feature.tasks.domain.TaskSection
import it.matteopinna.myroutines.feature.tasks.domain.groupTasks
import it.matteopinna.myroutines.feature.tasks.presentation.inbox.STOP_TIMEOUT_MS
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import kotlin.time.Clock

/** Shows only the tasks of one project or with one tag. */
sealed interface TaskFilter {
    data class ByProject(
        val id: String,
    ) : TaskFilter

    data class ByTag(
        val id: String,
    ) : TaskFilter
}

data class TasksUiState(
    val today: LocalDate,
    val sections: Map<TaskSection, List<Task>>,
    val projects: List<Project> = emptyList(),
    val tags: List<Label> = emptyList(),
    val filter: TaskFilter? = null,
) {
    val isEmpty: Boolean get() = sections.isEmpty()
}

class TasksViewModel(
    private val repository: TaskRepository,
    private val clock: Clock,
    projects: ProjectRepository,
    labels: LabelRepository,
    dependencies: DependencyRepository,
) : ViewModel() {
    private val queue = MessageQueue()
    val messages = queue.messages
    internal val actions = TaskActions(repository, dependencies, queue, viewModelScope)

    private val filter = MutableStateFlow<TaskFilter?>(null)

    val state: StateFlow<TasksUiState?> =
        combine(
            repository.observeTopLevel(),
            projects.observeAll(),
            labels.observeTags(),
            filter,
        ) { tasks, all, tags, current ->
            val today = clock.today()
            val open = all.filter { it.state.isOpen }
            // A filter on something deleted meanwhile shows everything again.
            val valid =
                when (current) {
                    is TaskFilter.ByProject -> current.takeIf { f -> all.any { it.id == f.id } }
                    is TaskFilter.ByTag -> current.takeIf { f -> tags.any { it.id == f.id } }
                    null -> null
                }
            val shown =
                when (valid) {
                    is TaskFilter.ByProject -> tasks.filter { it.projectId == valid.id }
                    is TaskFilter.ByTag -> tasks.filter { task -> task.tags.any { it.id == valid.id } }
                    null -> tasks
                }
            TasksUiState(today, groupTasks(shown, today), open, tags, valid)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), null)

    fun setFilter(value: TaskFilter?) {
        filter.value = value
    }

    fun add(title: String, onCreated: (String) -> Unit = {}) {
        if (title.isBlank()) return
        viewModelScope.launch {
            // A task added while filtering by project belongs to that project.
            val projectId = (state.value?.filter as? TaskFilter.ByProject)?.id
            val outcome = repository.create(TaskDetails(title = title, projectId = projectId))
            if (outcome is Outcome.Success) onCreated(outcome.value) else queue.reportFailure(outcome)
        }
    }

    fun toggleCompleted(task: Task) = actions.toggleCompleted(task)

    fun delete(task: Task) = actions.delete(task)
}
