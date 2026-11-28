package it.matteopinna.myroutines.feature.tasks.presentation.tasks

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.core.id.IdGenerator
import it.matteopinna.myroutines.core.time.today
import it.matteopinna.myroutines.core.work.Energy
import it.matteopinna.myroutines.core.work.WorkContext
import it.matteopinna.myroutines.designsystem.component.MessageQueue
import it.matteopinna.myroutines.designsystem.component.Selection
import it.matteopinna.myroutines.designsystem.component.UserMessage
import it.matteopinna.myroutines.feature.tasks.data.SavedViewStore
import it.matteopinna.myroutines.feature.tasks.data.TaskListSettings
import it.matteopinna.myroutines.feature.tasks.domain.BatchAction
import it.matteopinna.myroutines.feature.tasks.domain.BatchPreview
import it.matteopinna.myroutines.feature.tasks.domain.DependencyRepository
import it.matteopinna.myroutines.feature.tasks.domain.FitFilter
import it.matteopinna.myroutines.feature.tasks.domain.GroupKey
import it.matteopinna.myroutines.feature.tasks.domain.ItemTemplate
import it.matteopinna.myroutines.feature.tasks.domain.Label
import it.matteopinna.myroutines.feature.tasks.domain.LabelRepository
import it.matteopinna.myroutines.feature.tasks.domain.ListSetup
import it.matteopinna.myroutines.feature.tasks.domain.Project
import it.matteopinna.myroutines.feature.tasks.domain.ProjectRepository
import it.matteopinna.myroutines.feature.tasks.domain.SavedTaskView
import it.matteopinna.myroutines.feature.tasks.domain.Task
import it.matteopinna.myroutines.feature.tasks.domain.TaskDetails
import it.matteopinna.myroutines.feature.tasks.domain.TaskGroup
import it.matteopinna.myroutines.feature.tasks.domain.TaskGrouping
import it.matteopinna.myroutines.feature.tasks.domain.TaskLayout
import it.matteopinna.myroutines.feature.tasks.domain.TaskRepository
import it.matteopinna.myroutines.feature.tasks.domain.TaskTimeline
import it.matteopinna.myroutines.feature.tasks.domain.TaskView
import it.matteopinna.myroutines.feature.tasks.domain.TemplateKind
import it.matteopinna.myroutines.feature.tasks.domain.TemplateRepository
import it.matteopinna.myroutines.feature.tasks.domain.TimelineWindow
import it.matteopinna.myroutines.feature.tasks.domain.buildTimeline
import it.matteopinna.myroutines.feature.tasks.domain.groupTasksBy
import it.matteopinna.myroutines.feature.tasks.domain.matching
import it.matteopinna.myroutines.feature.tasks.domain.moveTargets
import it.matteopinna.myroutines.feature.tasks.domain.previewBatch
import it.matteopinna.myroutines.feature.tasks.domain.remove
import it.matteopinna.myroutines.feature.tasks.domain.restore
import it.matteopinna.myroutines.feature.tasks.domain.save
import it.matteopinna.myroutines.feature.tasks.presentation.inbox.STOP_TIMEOUT_MS
import it.matteopinna.myroutines.feature.tasks.resources.Res
import it.matteopinna.myroutines.feature.tasks.resources.saved_view_deleted
import it.matteopinna.myroutines.feature.tasks.resources.saved_view_saved
import it.matteopinna.myroutines.feature.tasks.resources.template_error
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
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
    val savedViews: List<SavedTaskView> = emptyList(),
    /** The saved view whose setup is on screen, if any. */
    val activeSavedView: SavedTaskView? = null,
    /** Only with the Timeline layout: the window of days and the bars in it. */
    val timeline: TaskTimeline? = null,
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

/** What the user picked: view, filter and fit, plus the saved views and the timeline position. */
private data class Picked(
    val filter: TaskFilter?,
    val view: TaskView,
    val fit: FitFilter,
    val saved: List<SavedTaskView>,
    val timeline: TimelinePosition,
)

/** Null start is "from today"; the screen sets how many days fit. */
private data class TimelinePosition(
    val start: LocalDate? = null,
    val days: Int = DEFAULT_TIMELINE_DAYS,
)

private const val DEFAULT_TIMELINE_DAYS = 7

class TasksViewModel(
    private val repository: TaskRepository,
    private val clock: Clock,
    projects: ProjectRepository,
    labels: LabelRepository,
    dependencies: DependencyRepository,
    private val listSettings: TaskListSettings,
    private val savedViews: SavedViewStore,
    private val ids: IdGenerator,
    private val templates: TemplateRepository,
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
    private val timeline = MutableStateFlow(TimelinePosition())

    val state: StateFlow<TasksUiState?> =
        combine(
            repository.observeTopLevel(),
            projects.observeAll(),
            labels.observeTags(),
            combine(filter, view, fit, savedViews.observe(), timeline, ::Picked),
            combine(selection, preview, listSettings.observeGrouping(), listSettings.observeLayout(), ::Shown),
        ) { tasks, all, tags, (current, shownView, chosenFit, saved, position), (picked, pending, grouping, layout) ->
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
            val setup = setupOf(valid, shownView, validFit, grouping, layout)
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
                savedViews = saved,
                activeSavedView = saved.matching(setup),
                timeline =
                    if (layout == TaskLayout.TIMELINE) {
                        buildTimeline(groups, TimelineWindow(position.start ?: today, position.days), today)
                    } else {
                        null
                    },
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

    fun shiftDates(task: Task, days: Int) = actions.shiftDates(task, days)

    /** Moves the timeline by whole windows: -1 back, +1 forward. */
    fun shiftTimeline(windows: Int) {
        val current = state.value?.timeline?.window ?: return
        timeline.value = timeline.value.copy(start = current.shifted(windows).start)
    }

    fun timelineToday() {
        timeline.value = timeline.value.copy(start = null)
    }

    /** How many days fit the screen; changes only the length, the first day stays. */
    fun setTimelineDays(days: Int) {
        if (days > 0 && days != timeline.value.days) timeline.value = timeline.value.copy(days = days)
    }

    /** Puts a saved view on screen: its view and filters here, grouping and layout in the device settings. */
    fun applySavedView(saved: SavedTaskView) {
        val setup = saved.setup
        filter.value =
            setup.projectId?.let { TaskFilter.ByProject(it) } ?: setup.tagId?.let { TaskFilter.ByTag(it) }
        view.value = setup.view
        fit.value = setup.fit
        selection.value = Selection.NONE
        viewModelScope.launch {
            listSettings.setGrouping(setup.grouping)
            listSettings.setLayout(setup.layout)
        }
    }

    /** Saves what is on screen as [name]; an existing view with that name takes the new setup. */
    fun saveCurrentView(name: String) {
        val current = state.value ?: return
        val setup = setupOf(current.filter, current.view, current.fit, current.grouping, current.layout)
        viewModelScope.launch {
            val saved = savedViews.observe().first()
            val updated = saved.save(name, setup, ids::newId)
            if (updated != saved) {
                savedViews.save(updated)
                queue.send(UserMessage(Res.string.saved_view_saved, args = listOf(name.trim())))
            }
        }
    }

    /** Removes a saved view, with Annulla putting it back in its place. */
    fun deleteSavedView(target: SavedTaskView) {
        viewModelScope.launch {
            val saved = savedViews.observe().first()
            val index = saved.indexOfFirst { it.id == target.id }
            if (index < 0) return@launch
            savedViews.save(saved.remove(target.id))
            val undo = {
                viewModelScope.launch { savedViews.save(savedViews.observe().first().restore(target, index)) }
                Unit
            }
            queue.send(UserMessage(Res.string.saved_view_deleted, args = listOf(target.name), undo = undo))
        }
    }

    fun startSelecting() {
        if (state.value?.layout == TaskLayout.TIMELINE) return
        selection.value = selection.value.enter()
    }

    fun toggleSelected(task: Task) {
        selection.value = selection.value.toggle(task.id)
    }

    fun selectAll() {
        if (state.value?.layout == TaskLayout.TIMELINE) return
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

    val taskTemplates: StateFlow<List<ItemTemplate>> =
        templates
            .observe(
                TemplateKind.TASK,
            ).stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    /** A new task from [template]; while filtering by project it goes into that project. */
    fun addFromTemplate(template: ItemTemplate, onCreated: (String) -> Unit) {
        viewModelScope.launch {
            val projectId = (state.value?.filter as? TaskFilter.ByProject)?.id
            when (val outcome = templates.createTask(template.id, projectId)) {
                is Outcome.Success -> onCreated(outcome.value)
                is Outcome.Failure -> queue.send(UserMessage(Res.string.template_error))
            }
        }
    }

    fun toggleCompleted(task: Task) = actions.toggleCompleted(task)

    fun delete(task: Task) = actions.delete(task)
}

private fun setupOf(
    filter: TaskFilter?,
    view: TaskView,
    fit: FitFilter,
    grouping: TaskGrouping,
    layout: TaskLayout,
) = ListSetup(
    view = view,
    projectId = (filter as? TaskFilter.ByProject)?.id,
    tagId = (filter as? TaskFilter.ByTag)?.id,
    fit = fit,
    grouping = grouping,
    layout = layout,
)
