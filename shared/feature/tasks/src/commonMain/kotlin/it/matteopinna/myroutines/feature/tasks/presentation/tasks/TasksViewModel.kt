package it.matteopinna.myroutines.feature.tasks.presentation.tasks

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.core.id.IdGenerator
import it.matteopinna.myroutines.core.time.ZoneProvider
import it.matteopinna.myroutines.core.time.today
import it.matteopinna.myroutines.designsystem.component.MessageQueue
import it.matteopinna.myroutines.designsystem.component.UserMessage
import it.matteopinna.myroutines.feature.tasks.data.ParentCompletionSettings
import it.matteopinna.myroutines.feature.tasks.data.SavedViewStore
import it.matteopinna.myroutines.feature.tasks.data.TaskListSettings
import it.matteopinna.myroutines.feature.tasks.domain.BatchAction
import it.matteopinna.myroutines.feature.tasks.domain.CustomFieldFilters
import it.matteopinna.myroutines.feature.tasks.domain.CustomFieldRepository
import it.matteopinna.myroutines.feature.tasks.domain.DependencyRepository
import it.matteopinna.myroutines.feature.tasks.domain.FieldScope
import it.matteopinna.myroutines.feature.tasks.domain.FitFilter
import it.matteopinna.myroutines.feature.tasks.domain.GroupKey
import it.matteopinna.myroutines.feature.tasks.domain.ItemTemplate
import it.matteopinna.myroutines.feature.tasks.domain.LabelRepository
import it.matteopinna.myroutines.feature.tasks.domain.ProjectCatalog
import it.matteopinna.myroutines.feature.tasks.domain.SavedTaskView
import it.matteopinna.myroutines.feature.tasks.domain.ScheduleFilter
import it.matteopinna.myroutines.feature.tasks.domain.Task
import it.matteopinna.myroutines.feature.tasks.domain.TaskDetails
import it.matteopinna.myroutines.feature.tasks.domain.TaskGrouping
import it.matteopinna.myroutines.feature.tasks.domain.TaskLayout
import it.matteopinna.myroutines.feature.tasks.domain.TaskRepository
import it.matteopinna.myroutines.feature.tasks.domain.TaskView
import it.matteopinna.myroutines.feature.tasks.domain.TemplateKind
import it.matteopinna.myroutines.feature.tasks.domain.TemplateRepository
import it.matteopinna.myroutines.feature.tasks.domain.save
import it.matteopinna.myroutines.feature.tasks.presentation.inbox.STOP_TIMEOUT_MS
import it.matteopinna.myroutines.feature.tasks.resources.Res
import it.matteopinna.myroutines.feature.tasks.resources.template_error
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlin.time.Clock

class TasksViewModel(
    private val repository: TaskRepository,
    private val clock: Clock,
    private val zones: ZoneProvider,
    projects: ProjectCatalog,
    labels: LabelRepository,
    customFields: CustomFieldRepository,
    dependencies: DependencyRepository,
    listSettings: TaskListSettings,
    savedViews: SavedViewStore,
    ids: IdGenerator,
    private val templates: TemplateRepository,
    private val parentCompletion: ParentCompletionSettings,
) : ViewModel() {
    private val queue = MessageQueue()
    val messages = queue.messages
    internal val actions = TaskActions(repository, dependencies, parentCompletion, queue, viewModelScope)

    private val controls = TaskListControls(listSettings, viewModelScope)
    private val views = SavedViewEditor(savedViews, ids, queue, viewModelScope)
    private val selecting = TaskSelectionController(TaskBatchRunner(repository, queue, viewModelScope))

    private val tasksData =
        combine(repository.observeTopLevel(), projects.observeAll(), labels.observeTags(), ::TasksData)
    private val customData =
        combine(
            customFields.observeFields(FieldScope.TASK),
            customFields.observeTaskValues(),
            customFields.observeLinkTargets(),
            ::CustomData,
        )
    private val picked = combine(controls.picked, savedViews.observe(), controls.timeline, ::Picked)

    private val shown =
        combine(
            selecting.selection,
            selecting.preview,
            listSettings.observeGrouping(),
            listSettings.observeCustomFieldGroupingId(),
            listSettings.observeLayout(),
            ::Shown,
        )

    val state: StateFlow<TasksUiState?> =
        combine(tasksData, customData, picked, shown) { data, custom, chosen, display ->
            buildTasksState(data, custom, chosen, display, clock.today(zones.current()))
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), null)

    fun setFilter(value: TaskFilter?) = controls.setFilter(value)

    fun setView(value: TaskView) = controls.setView(value)

    fun setFit(value: FitFilter) = controls.setFit(value)

    fun setCustomFieldFilters(value: CustomFieldFilters) = controls.setCustomFieldFilters(value)

    fun setSchedule(value: ScheduleFilter) = controls.setSchedule(value)

    fun setGrouping(value: TaskGrouping) = controls.setGrouping(value)

    fun setCustomFieldGrouping(fieldId: String) = controls.setCustomFieldGrouping(fieldId)

    fun setLayout(value: TaskLayout) = controls.setLayout(value)

    fun move(task: Task, target: GroupKey) = actions.move(task, target)

    fun shiftDates(task: Task, days: Int) = actions.shiftDates(task, days)

    /** Moves the timeline by whole windows: -1 back, +1 forward. */
    fun shiftTimeline(windows: Int) {
        val current = state.value?.timeline?.window ?: return
        controls.shiftTimeline(current, windows)
    }

    fun timelineToday() = controls.timelineToday()

    /** How many days fit the screen; changes only the length, the first day stays. */
    fun setTimelineDays(days: Int) = controls.setTimelineDays(days)

    /** Puts a saved view on screen: its view and filters here, grouping and layout in the device settings. */
    fun applySavedView(saved: SavedTaskView) {
        selecting.reset()
        controls.apply(saved.setup)
    }

    /** Saves what is on screen as [name]; an existing view with that name takes the new setup. */
    fun saveCurrentView(name: String) {
        val current = state.value ?: return
        views.save(
            name,
            setupOf(
                current.filter,
                current.view,
                current.fit,
                current.customFieldFilters,
                current.grouping,
                current.customFieldGroupingId,
                current.layout,
                current.schedule,
            ),
        )
    }

    /** Removes a saved view, with Annulla putting it back in its place. */
    fun deleteSavedView(target: SavedTaskView) = views.delete(target)

    fun startSelecting() {
        if (state.value?.layout == TaskLayout.TIMELINE) return
        selecting.enter()
    }

    fun toggleSelected(task: Task) = selecting.toggle(task)

    fun selectAll() {
        if (state.value?.layout == TaskLayout.TIMELINE) return
        val visible = state.value?.visibleTasks ?: return
        selecting.selectAll(visible)
    }

    fun clearSelection() = selecting.clear()

    /** Shows what [action] would do to the selected tasks and waits for the user to confirm. */
    fun requestBatch(action: BatchAction) {
        val selected = state.value?.selectedTasks ?: return
        selecting.request(action, selected)
    }

    fun dismissPreview() = selecting.dismiss()

    fun confirmBatch() = selecting.confirm()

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
