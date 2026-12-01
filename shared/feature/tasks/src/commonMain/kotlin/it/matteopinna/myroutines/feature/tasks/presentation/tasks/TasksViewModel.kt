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
import it.matteopinna.myroutines.feature.tasks.data.ParentCompletionSettings
import it.matteopinna.myroutines.feature.tasks.data.SavedViewStore
import it.matteopinna.myroutines.feature.tasks.data.TaskListSettings
import it.matteopinna.myroutines.feature.tasks.domain.BatchAction
import it.matteopinna.myroutines.feature.tasks.domain.BatchPreview
import it.matteopinna.myroutines.feature.tasks.domain.CustomField
import it.matteopinna.myroutines.feature.tasks.domain.CustomFieldFilters
import it.matteopinna.myroutines.feature.tasks.domain.CustomFieldGrouping
import it.matteopinna.myroutines.feature.tasks.domain.CustomFieldRepository
import it.matteopinna.myroutines.feature.tasks.domain.DependencyRepository
import it.matteopinna.myroutines.feature.tasks.domain.FieldKind
import it.matteopinna.myroutines.feature.tasks.domain.FieldScope
import it.matteopinna.myroutines.feature.tasks.domain.FieldValues
import it.matteopinna.myroutines.feature.tasks.domain.FitFilter
import it.matteopinna.myroutines.feature.tasks.domain.GroupKey
import it.matteopinna.myroutines.feature.tasks.domain.ItemTemplate
import it.matteopinna.myroutines.feature.tasks.domain.Label
import it.matteopinna.myroutines.feature.tasks.domain.LabelRepository
import it.matteopinna.myroutines.feature.tasks.domain.LinkChoice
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
    val customFieldChoices: List<TaskCustomFieldChoices> = emptyList(),
    val customFieldFilters: CustomFieldFilters = CustomFieldFilters(),
    val customFieldGroupingId: String? = null,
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

data class TaskCustomFieldOption(
    val value: String,
    val label: String,
)

data class TaskCustomFieldChoices(
    val field: CustomField,
    val options: List<TaskCustomFieldOption>,
)

/** Selection, pending batch and the device's way of showing the list, combined in one flow. */
private data class Shown(
    val selection: Selection,
    val preview: BatchPreview?,
    val grouping: TaskGrouping,
    val customFieldGroupingId: String?,
    val layout: TaskLayout,
)

private data class TasksData(
    val tasks: List<Task>,
    val projects: List<Project>,
    val tags: List<Label>,
)

private data class CustomData(
    val fields: List<CustomField>,
    val values: Map<String, Map<String, String>>,
    val links: List<LinkChoice>,
)

/** What the user picked: view, filter and fit, plus the saved views and the timeline position. */
private data class PickedControls(
    val filter: TaskFilter?,
    val view: TaskView,
    val fit: FitFilter,
    val customFieldFilters: CustomFieldFilters,
)

private data class Picked(
    val controls: PickedControls,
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
    private val customFields: CustomFieldRepository,
    dependencies: DependencyRepository,
    private val listSettings: TaskListSettings,
    private val savedViews: SavedViewStore,
    private val ids: IdGenerator,
    private val templates: TemplateRepository,
    private val parentCompletion: ParentCompletionSettings,
) : ViewModel() {
    private val queue = MessageQueue()
    val messages = queue.messages
    internal val actions = TaskActions(repository, dependencies, parentCompletion, queue, viewModelScope)
    private val batches = TaskBatchRunner(repository, queue, viewModelScope)

    private val filter = MutableStateFlow<TaskFilter?>(null)
    private val view = MutableStateFlow(TaskView.ALL)
    private val fit = MutableStateFlow(FitFilter())
    private val customFieldFilters = MutableStateFlow(CustomFieldFilters())
    private val selection = MutableStateFlow(Selection.NONE)
    private val preview = MutableStateFlow<BatchPreview?>(null)
    private val timeline = MutableStateFlow(TimelinePosition())

    private val tasksData =
        combine(repository.observeTopLevel(), projects.observeAll(), labels.observeTags(), ::TasksData)
    private val customData =
        combine(
            customFields.observeFields(FieldScope.TASK),
            customFields.observeTaskValues(),
            customFields.observeLinkTargets(),
            ::CustomData,
        )
    private val picked =
        combine(
            combine(filter, view, fit, customFieldFilters, ::PickedControls),
            savedViews.observe(),
            timeline,
            ::Picked,
        )

    val state: StateFlow<TasksUiState?> =
        combine(
            tasksData,
            customData,
            picked,
            combine(
                selection,
                preview,
                listSettings.observeGrouping(),
                listSettings.observeCustomFieldGroupingId(),
                listSettings.observeLayout(),
                ::Shown,
            ),
        ) {
            (tasks, all, tags),
            (fields, storedValues, links),
            (controls, saved, position),
            (picked, pending, grouping, storedCustomFieldGroupingId, layout),
            ->
            val (current, shownView, chosenFit, chosenCustomFilters) = controls
            val today = clock.today()
            val open = all.filter { it.state.isOpen }
            val valuesByTask = withCalculatedValues(fields, storedValues)
            val customFieldChoices = taskCustomFieldChoices(fields, valuesByTask, links)
            val customFieldGroupingId =
                storedCustomFieldGroupingId
                    ?.takeIf { id -> customFieldChoices.any { it.field.id == id } }
                    .takeIf { grouping == TaskGrouping.CUSTOM_FIELD }
            val effectiveGrouping =
                if (grouping == TaskGrouping.CUSTOM_FIELD && customFieldGroupingId == null) {
                    TaskGrouping.DATE
                } else {
                    grouping
                }
            val customFieldGrouping =
                customFieldGroupingId?.let { fieldId ->
                    val choices = customFieldChoices.first { it.field.id == fieldId }
                    CustomFieldGrouping(
                        fieldId = fieldId,
                        valuesByTask =
                            valuesByTask
                                .mapNotNull { (taskId, values) ->
                                    values[fieldId]?.let { taskId to it }
                                }.toMap(),
                        valueOrder = choices.options.map { it.value },
                    )
                }
            val availableCustomValues =
                customFieldChoices.associate { choices ->
                    choices.field.id to choices.options.mapTo(mutableSetOf()) { it.value }
                }
            val validCustomFilters = chosenCustomFilters.validFor(availableCustomValues)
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
                    shown.filter {
                        shownView.includes(it) &&
                            validFit.includes(it) &&
                            validCustomFilters.includes(valuesByTask[it.id].orEmpty())
                    },
                    today,
                    effectiveGrouping,
                    all.map { it.id },
                    customFieldGrouping,
                )
            val visible = groups.flatMapTo(mutableSetOf()) { group -> group.tasks.map { it.id } }
            val setup =
                setupOf(
                    valid,
                    shownView,
                    validFit,
                    validCustomFilters,
                    effectiveGrouping,
                    customFieldGroupingId,
                    layout,
                )
            TasksUiState(
                today = today,
                groups = groups,
                projects = open,
                projectNames = all.associateBy { it.id },
                grouping = effectiveGrouping,
                layout = layout,
                tags = tags,
                filter = valid,
                view = shownView,
                fit = validFit,
                contexts = WorkContext.entries.filter { value -> tasks.any { it.context == value } },
                energies = Energy.entries.filter { value -> tasks.any { it.energy == value } },
                customFieldChoices = customFieldChoices,
                customFieldFilters = validCustomFilters,
                customFieldGroupingId = customFieldGroupingId,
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

    fun setCustomFieldFilters(value: CustomFieldFilters) {
        customFieldFilters.value = value
    }

    fun setGrouping(value: TaskGrouping) {
        viewModelScope.launch { listSettings.setGrouping(value) }
    }

    fun setCustomFieldGrouping(fieldId: String) {
        viewModelScope.launch {
            listSettings.setCustomFieldGroupingId(fieldId)
            listSettings.setGrouping(TaskGrouping.CUSTOM_FIELD)
        }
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
        customFieldFilters.value = setup.customFieldFilters
        selection.value = Selection.NONE
        viewModelScope.launch {
            listSettings.setCustomFieldGroupingId(setup.customFieldGroupingId)
            listSettings.setGrouping(setup.grouping)
            listSettings.setLayout(setup.layout)
        }
    }

    /** Saves what is on screen as [name]; an existing view with that name takes the new setup. */
    fun saveCurrentView(name: String) {
        val current = state.value ?: return
        val setup =
            setupOf(
                current.filter,
                current.view,
                current.fit,
                current.customFieldFilters,
                current.grouping,
                current.customFieldGroupingId,
                current.layout,
            )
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
    customFieldFilters: CustomFieldFilters,
    grouping: TaskGrouping,
    customFieldGroupingId: String?,
    layout: TaskLayout,
) = ListSetup(
    view = view,
    projectId = (filter as? TaskFilter.ByProject)?.id,
    tagId = (filter as? TaskFilter.ByTag)?.id,
    fit = fit,
    customFieldFilters = customFieldFilters,
    grouping = grouping,
    customFieldGroupingId = customFieldGroupingId.takeIf { grouping == TaskGrouping.CUSTOM_FIELD },
    layout = layout,
)

private fun withCalculatedValues(
    fields: List<CustomField>,
    values: Map<String, Map<String, String>>,
): Map<String, Map<String, String>> =
    values.mapValues { (_, stored) ->
        val calculated =
            FieldValues
                .calculated(fields, stored)
                .mapNotNull { (fieldId, value) ->
                    value?.let { fieldId to FieldValues.plain(it) }
                }.toMap()
        stored + calculated
    }

private fun taskCustomFieldChoices(
    fields: List<CustomField>,
    values: Map<String, Map<String, String>>,
    links: List<LinkChoice>,
): List<TaskCustomFieldChoices> =
    fields.mapNotNull { field ->
        val present = values.values.mapNotNull { it[field.id] }.toSet()
        if (present.isEmpty()) return@mapNotNull null
        val ordered =
            when (field.kind) {
                FieldKind.SELECT -> {
                    field.options.filter { it in present }
                }

                FieldKind.BOOLEAN -> {
                    listOf(FieldValues.TRUE, FieldValues.FALSE).filter { it in present }
                }

                FieldKind.NUMBER, FieldKind.DURATION, FieldKind.PERCENTAGE, FieldKind.RATING, FieldKind.CALCULATED -> {
                    present.sortedBy { it.toDoubleOrNull() ?: Double.POSITIVE_INFINITY }
                }

                else -> {
                    present.sortedBy(String::lowercase)
                }
            }
        TaskCustomFieldChoices(
            field = field,
            options =
                ordered.map { value ->
                    TaskCustomFieldOption(
                        value = value,
                        label =
                            if (field.kind == FieldKind.LINK) {
                                links.firstOrNull { it.id == value }?.title ?: value
                            } else {
                                value
                            },
                    )
                },
        )
    }
