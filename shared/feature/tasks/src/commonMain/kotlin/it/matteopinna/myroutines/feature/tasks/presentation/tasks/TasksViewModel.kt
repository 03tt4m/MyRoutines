package it.matteopinna.myroutines.feature.tasks.presentation.tasks

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.core.time.today
import it.matteopinna.myroutines.core.work.Energy
import it.matteopinna.myroutines.core.work.WorkContext
import it.matteopinna.myroutines.designsystem.component.MessageQueue
import it.matteopinna.myroutines.designsystem.component.Selection
import it.matteopinna.myroutines.feature.tasks.data.TaskListSettings
import it.matteopinna.myroutines.feature.tasks.domain.BatchAction
import it.matteopinna.myroutines.feature.tasks.domain.BatchPreview
import it.matteopinna.myroutines.feature.tasks.domain.DependencyRepository
import it.matteopinna.myroutines.feature.tasks.domain.FitFilter
import it.matteopinna.myroutines.feature.tasks.domain.GroupKey
import it.matteopinna.myroutines.feature.tasks.domain.Label
import it.matteopinna.myroutines.feature.tasks.domain.LabelRepository
import it.matteopinna.myroutines.feature.tasks.domain.Project
import it.matteopinna.myroutines.feature.tasks.domain.ProjectRepository
import it.matteopinna.myroutines.feature.tasks.domain.Task
import it.matteopinna.myroutines.feature.tasks.domain.TaskDetails
import it.matteopinna.myroutines.feature.tasks.domain.TaskGroup
import it.matteopinna.myroutines.feature.tasks.domain.TaskGrouping
import it.matteopinna.myroutines.feature.tasks.domain.TaskLayout
import it.matteopinna.myroutines.feature.tasks.domain.TaskRepository
import it.matteopinna.myroutines.feature.tasks.domain.TaskView
import it.matteopinna.myroutines.feature.tasks.domain.groupTasksBy
import it.matteopinna.myroutines.feature.tasks.domain.moveTargets
import it.matteopinna.myroutines.feature.tasks.domain.previewBatch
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
    val groups: List<TaskGroup>,
    /** Open projects: filters, batch moves and board moves. */
    val projects: List<Project> = emptyList(),
    /** Every project by id, closed ones too, for the titles of the project groups. */
    val projectNames: Map<String, Project> = emptyMap(),
    val grouping: TaskGrouping = TaskGrouping.DATE,
    val layout: TaskLayout = TaskLayout.LIST,
    val tags: List<Label> = emptyList(),
    val filter: TaskFilter? = null,
    val view: TaskView = TaskView.ALL,
    val fit: FitFilter = FitFilter(),
    /** Contexts and energy levels some task has: the only ones worth a chip. */
    val contexts: List<WorkContext> = emptyList(),
    val energies: List<Energy> = emptyList(),
    /** At least one task exists, whatever the view and the filter show. */
    val hasTasks: Boolean = groups.isNotEmpty(),
    val selection: Selection = Selection.NONE,
    /** A batch waiting for the user's confirmation. */
    val preview: BatchPreview? = null,
) {
    val isEmpty: Boolean get() = groups.isEmpty()

    val visibleTasks: List<Task> get() = groups.flatMap { it.tasks }

    /** Groups the task can be moved to on the board; empty when the grouping is derived (date, duration). */
    fun moveTargetsOf(task: Task): List<GroupKey> = moveTargets(task, grouping, projects.map { it.id })

    val selectedTasks: List<Task> get() = visibleTasks.filter { selection.isSelected(it.id) }
}

/** Selection, pending batch and the device's way of showing the list, combined in one flow. */
private data class Shown(
    val selection: Selection,
    val preview: BatchPreview?,
    val grouping: TaskGrouping,
    val layout: TaskLayout,
)

class TasksViewModel(
    private val repository: TaskRepository,
    private val clock: Clock,
    projects: ProjectRepository,
    labels: LabelRepository,
    dependencies: DependencyRepository,
    private val listSettings: TaskListSettings,
) : ViewModel() {
    private val queue = MessageQueue()
    val messages = queue.messages
    internal val actions = TaskActions(repository, dependencies, queue, viewModelScope)
    private val batches = TaskBatchRunner(repository, queue, viewModelScope)

    private val filter = MutableStateFlow<TaskFilter?>(null)
    private val view = MutableStateFlow(TaskView.ALL)
    private val fit = MutableStateFlow(FitFilter())
    private val selection = MutableStateFlow(Selection.NONE)
    private val preview = MutableStateFlow<BatchPreview?>(null)

    val state: StateFlow<TasksUiState?> =
        combine(
            repository.observeTopLevel(),
            projects.observeAll(),
            labels.observeTags(),
            combine(filter, view, fit, ::Triple),
            combine(selection, preview, listSettings.observeGrouping(), listSettings.observeLayout(), ::Shown),
        ) { tasks, all, tags, (current, shownView, chosenFit), (picked, pending, grouping, layout) ->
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
            val validFit = chosenFit.validFor(tasks)
            val groups =
                groupTasksBy(
                    shown.filter { shownView.includes(it) && validFit.includes(it) },
                    today,
                    grouping,
                    all.map { it.id },
                )
            val visible = groups.flatMapTo(mutableSetOf()) { group -> group.tasks.map { it.id } }
            TasksUiState(
                today = today,
                groups = groups,
                projects = open,
                projectNames = all.associateBy { it.id },
                grouping = grouping,
                layout = layout,
                tags = tags,
                filter = valid,
                view = shownView,
                fit = validFit,
                contexts = WorkContext.entries.filter { value -> tasks.any { it.context == value } },
                energies = Energy.entries.filter { value -> tasks.any { it.energy == value } },
                hasTasks = tasks.isNotEmpty(),
                // Tasks that left the list (deleted, filtered out) leave the selection too.
                selection = picked.retainOnly(visible),
                preview = pending?.takeIf { p -> p.affected.any { it.id in visible } },
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), null)

    fun setFilter(value: TaskFilter?) {
        filter.value = value
    }

    fun setView(value: TaskView) {
        view.value = value
    }

    fun setFit(value: FitFilter) {
        fit.value = value
    }

    fun setGrouping(value: TaskGrouping) {
        viewModelScope.launch { listSettings.setGrouping(value) }
    }

    fun setLayout(value: TaskLayout) {
        viewModelScope.launch { listSettings.setLayout(value) }
    }

    fun move(task: Task, target: GroupKey) = actions.move(task, target)

    fun startSelecting() {
        selection.value = selection.value.enter()
    }

    fun toggleSelected(task: Task) {
        selection.value = selection.value.toggle(task.id)
    }

    fun selectAll() {
        val visible = state.value?.visibleTasks ?: return
        selection.value = Selection.NONE.selectAll(visible.map { it.id })
    }

    fun clearSelection() {
        selection.value = Selection.NONE
        preview.value = null
    }

    /** Shows what [action] would do to the selected tasks and waits for the user to confirm. */
    fun requestBatch(action: BatchAction) {
        val selected = state.value?.selectedTasks ?: return
        if (selected.isNotEmpty()) preview.value = previewBatch(action, selected)
    }

    fun dismissPreview() {
        preview.value = null
    }

    fun confirmBatch() {
        val pending = preview.value ?: return
        preview.value = null
        batches.run(pending)
        selection.value = Selection.NONE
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
