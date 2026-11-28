package it.matteopinna.myroutines.feature.tasks.presentation.projects

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import it.matteopinna.myroutines.core.error.AppError
import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.core.time.today
import it.matteopinna.myroutines.designsystem.component.MessageQueue
import it.matteopinna.myroutines.designsystem.component.UserMessage
import it.matteopinna.myroutines.feature.tasks.domain.DependencyRepository
import it.matteopinna.myroutines.feature.tasks.domain.Label
import it.matteopinna.myroutines.feature.tasks.domain.LabelRepository
import it.matteopinna.myroutines.feature.tasks.domain.Project
import it.matteopinna.myroutines.feature.tasks.domain.ProjectOverview
import it.matteopinna.myroutines.feature.tasks.domain.ProjectRepository
import it.matteopinna.myroutines.feature.tasks.domain.ProjectState
import it.matteopinna.myroutines.feature.tasks.domain.ProjectTime
import it.matteopinna.myroutines.feature.tasks.domain.Task
import it.matteopinna.myroutines.feature.tasks.domain.TaskDetails
import it.matteopinna.myroutines.feature.tasks.domain.TaskRepository
import it.matteopinna.myroutines.feature.tasks.domain.projectOverview
import it.matteopinna.myroutines.feature.tasks.presentation.inbox.STOP_TIMEOUT_MS
import it.matteopinna.myroutines.feature.tasks.presentation.tasks.TaskActions
import it.matteopinna.myroutines.feature.tasks.resources.Res
import it.matteopinna.myroutines.feature.tasks.resources.project_error_dates
import it.matteopinna.myroutines.feature.tasks.resources.project_error_name
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import kotlin.time.Clock
import kotlin.time.Duration.Companion.days

private const val RECENT_DAYS = 7

data class ProjectsUiState(
    val open: List<Project>,
    val closed: List<Project>,
    val categories: List<Label>,
)

class ProjectsViewModel(
    projects: ProjectRepository,
    labels: LabelRepository,
) : ViewModel() {
    val state: StateFlow<ProjectsUiState?> =
        combine(projects.observeAll(), labels.observeCategories()) { all, categories ->
            val (open, closed) = all.partition { it.state.isOpen }
            ProjectsUiState(open, closed, categories)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), null)
}

/** One project: its fields in a draft saved with "Salva", its tasks saved as they change. */
class ProjectEditorViewModel(
    private val projectId: String,
    private val projects: ProjectRepository,
    private val tasks: TaskRepository,
    labels: LabelRepository,
    clock: Clock,
    dependencies: DependencyRepository,
) : ViewModel() {
    private val queue = MessageQueue()
    val messages = queue.messages
    internal val actions = TaskActions(tasks, dependencies, queue, viewModelScope)
    private val mutableDraft = MutableStateFlow<Project?>(null)
    val draft: StateFlow<Project?> = mutableDraft
    val today: LocalDate = clock.today()
    val isNew: Boolean get() = projectId.isBlank()

    val projectTasks: StateFlow<List<Task>> =
        (if (isNew) flowOf(emptyList()) else projects.observeTasks(projectId))
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    /** Live progress, which the draft does not track. */
    val stored: StateFlow<Project?> =
        (if (isNew) flowOf(null) else projects.observe(projectId))
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), null)

    val categories: StateFlow<List<Label>> =
        labels.observeCategories().stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    /** Ledger time on the project: all of it and the last seven days. */
    val time: StateFlow<ProjectTime> =
        (
            if (isNew) {
                flowOf(ProjectTime.NONE)
            } else {
                projects.observeTime(projectId, (clock.now() - RECENT_DAYS.days).toEpochMilliseconds())
            }
        ).stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), ProjectTime.NONE)

    /** Where the project stands, from its saved fields and tasks (not the draft being edited). */
    val overview: StateFlow<ProjectOverview?> =
        combine(stored, projectTasks) { project, list ->
            project?.let { projectOverview(it, list, today) }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), null)

    init {
        viewModelScope.launch {
            mutableDraft.value = if (isNew) Project(id = "", name = "") else projects.observe(projectId).first()
        }
    }

    fun update(transform: (Project) -> Project) = mutableDraft.update { it?.let(transform) }

    fun save(onSaved: (String) -> Unit) {
        val current = mutableDraft.value ?: return
        viewModelScope.launch {
            when (val outcome = projects.save(current)) {
                is Outcome.Success -> {
                    // The "new" editor is reused for the next new project: start it empty again.
                    if (isNew) mutableDraft.value = Project(id = "", name = "")
                    onSaved(outcome.value)
                }

                is Outcome.Failure -> {
                    val error = outcome.error
                    when {
                        error is AppError.Validation && error.field == "name" -> {
                            queue.send(
                                UserMessage(Res.string.project_error_name),
                            )
                        }

                        error is AppError.Validation -> {
                            queue.send(UserMessage(Res.string.project_error_dates))
                        }

                        else -> {
                            queue.reportFailure(outcome)
                        }
                    }
                }
            }
        }
    }

    /** Changing the state is saved at once, like closing a task. */
    fun setState(state: ProjectState) {
        update { it.copy(state = state) }
        if (!isNew) save {}
    }

    fun delete(onDeleted: () -> Unit) {
        if (isNew) return onDeleted()
        viewModelScope.launch {
            val outcome = projects.delete(projectId)
            if (outcome is Outcome.Success) onDeleted() else queue.reportFailure(outcome)
        }
    }

    fun addTask(title: String) {
        if (title.isBlank() || isNew) return
        viewModelScope.launch { queue.reportFailure(tasks.create(TaskDetails(title = title, projectId = projectId))) }
    }

    fun toggleTask(task: Task) = actions.toggleCompleted(task)
}
