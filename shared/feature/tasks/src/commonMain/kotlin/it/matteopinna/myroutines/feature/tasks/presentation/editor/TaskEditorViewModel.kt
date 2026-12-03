package it.matteopinna.myroutines.feature.tasks.presentation.editor

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import it.matteopinna.myroutines.core.error.AppError
import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.core.time.today
import it.matteopinna.myroutines.database.Place
import it.matteopinna.myroutines.database.PlaceRepository
import it.matteopinna.myroutines.database.ledger.TaskDurationLearner
import it.matteopinna.myroutines.designsystem.component.MessageQueue
import it.matteopinna.myroutines.designsystem.component.UserMessage
import it.matteopinna.myroutines.feature.tasks.data.ParentCompletionSettings
import it.matteopinna.myroutines.feature.tasks.data.SqlDependencyRepository
import it.matteopinna.myroutines.feature.tasks.domain.ChecklistItem
import it.matteopinna.myroutines.feature.tasks.domain.CustomField
import it.matteopinna.myroutines.feature.tasks.domain.CustomFieldRepository
import it.matteopinna.myroutines.feature.tasks.domain.DependencyKind
import it.matteopinna.myroutines.feature.tasks.domain.DependencyLink
import it.matteopinna.myroutines.feature.tasks.domain.DependencyNode
import it.matteopinna.myroutines.feature.tasks.domain.DependencyOperator
import it.matteopinna.myroutines.feature.tasks.domain.DependencyRepository
import it.matteopinna.myroutines.feature.tasks.domain.FieldScope
import it.matteopinna.myroutines.feature.tasks.domain.Label
import it.matteopinna.myroutines.feature.tasks.domain.LabelRepository
import it.matteopinna.myroutines.feature.tasks.domain.Project
import it.matteopinna.myroutines.feature.tasks.domain.ProjectDetailsRepository
import it.matteopinna.myroutines.feature.tasks.domain.ProjectMilestone
import it.matteopinna.myroutines.feature.tasks.domain.ProjectRepository
import it.matteopinna.myroutines.feature.tasks.domain.RecurrenceRepository
import it.matteopinna.myroutines.feature.tasks.domain.RecurrenceRule
import it.matteopinna.myroutines.feature.tasks.domain.StateHistoryEntry
import it.matteopinna.myroutines.feature.tasks.domain.Task
import it.matteopinna.myroutines.feature.tasks.domain.TaskDependencies
import it.matteopinna.myroutines.feature.tasks.domain.TaskDetails
import it.matteopinna.myroutines.feature.tasks.domain.TaskRepository
import it.matteopinna.myroutines.feature.tasks.domain.TaskState
import it.matteopinna.myroutines.feature.tasks.domain.TemplateRepository
import it.matteopinna.myroutines.feature.tasks.domain.details
import it.matteopinna.myroutines.feature.tasks.presentation.fields.CustomValues
import it.matteopinna.myroutines.feature.tasks.presentation.inbox.STOP_TIMEOUT_MS
import it.matteopinna.myroutines.feature.tasks.presentation.tasks.TaskActions
import it.matteopinna.myroutines.feature.tasks.resources.Res
import it.matteopinna.myroutines.feature.tasks.resources.deps_cycle
import it.matteopinna.myroutines.feature.tasks.resources.repeat_error
import it.matteopinna.myroutines.feature.tasks.resources.repeat_skipped
import it.matteopinna.myroutines.feature.tasks.resources.repeat_stopped
import it.matteopinna.myroutines.feature.tasks.resources.template_error_name
import it.matteopinna.myroutines.feature.tasks.resources.template_saved
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import kotlin.time.Clock

/**
 * Edits one task. Text fields are saved shortly after typing stops, so the user never has to press
 * "Salva" and nothing is lost if the app is closed (local-first).
 */
class TaskEditorViewModel(
    val taskId: String,
    private val repository: TaskRepository,
    clock: Clock,
    projectRepository: ProjectRepository,
    private val labels: LabelRepository,
    private val dependencies: DependencyRepository,
    private val recurrence: RecurrenceRepository,
    projectDetails: ProjectDetailsRepository,
    fields: CustomFieldRepository,
    private val templates: TemplateRepository,
    private val placeRepository: PlaceRepository,
    private val parentCompletion: ParentCompletionSettings,
    private val durationLearner: TaskDurationLearner,
) : ViewModel() {
    private val queue = MessageQueue()
    val messages = queue.messages
    internal val actions = TaskActions(repository, dependencies, parentCompletion, queue, viewModelScope)
    internal val customValues = CustomValues(fields, taskId, FieldScope.TASK, queue, viewModelScope)

    val today: LocalDate = clock.today()

    val task: StateFlow<Task?> =
        repository
            .observeTask(taskId)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), null)

    val subtasks: StateFlow<List<Task>> =
        repository
            .observeSubtasks(taskId)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val checklist: StateFlow<List<ChecklistItem>> =
        repository
            .observeChecklist(taskId)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    /** Open projects, plus the task's own project even if closed, so the selector can show it. */
    val projects: StateFlow<List<Project>> =
        combine(projectRepository.observeAll(), task) { all, current ->
            all.filter { it.state.isOpen || it.id == current?.projectId }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val categories: StateFlow<List<Label>> =
        labels.observeCategories().stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val tags: StateFlow<List<Label>> =
        labels.observeTags().stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val rule: StateFlow<RecurrenceRule?> =
        recurrence.observeRule(taskId).stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), null)

    val links: StateFlow<TaskDependencies> =
        dependencies
            .observe(taskId)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), TaskDependencies())

    /** The nested dependency tree, or null when the task uses the flat prerequisites (ADR 0006). */
    val tree: StateFlow<DependencyNode?> =
        dependencies
            .observeTree(taskId)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), null)

    /** Custom fields of tasks, for the "field" trigger condition. */
    val customFields: StateFlow<List<CustomField>> =
        fields
            .observeFields(FieldScope.TASK)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    /** Open tasks this one could wait for: not itself and not those it already waits for. */
    val prerequisiteCandidates: StateFlow<List<Task>> =
        combine(repository.observeTopLevel(), links) { all, current ->
            val linked = current.prerequisites.map { it.taskId }.toSet()
            all.filter { it.state.isOpen && it.id != taskId && it.id !in linked }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    /** Open top-level tasks this one could be moved under: not itself and not its descendants. */
    val parentCandidates: StateFlow<List<Task>> =
        combine(repository.observeTopLevel(), subtasks) { all, children ->
            val descendants = children.map { it.id }.toSet()
            all.filter { it.state.isOpen && it.id != taskId && it.id !in descendants }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    /** Places available for the task location selectors (spec §3 punto 25 Luoghi). */
    val places: StateFlow<List<Place>> =
        placeRepository.observeAllPlaces().stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            emptyList(),
        )

    /** State transitions of this task, oldest first, with the optional reason (spec §3 States). */
    val stateHistory: StateFlow<List<StateHistoryEntry>> =
        repository
            .observeStateHistory(taskId)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    /** Suggested estimate in minutes, learned from the Activity Ledger (B3 part 1, spec §7). */
    val suggestedEstimateMinutes: StateFlow<Int?> =
        combine(task, durationLearner.observeEnabled()) { current, enabled ->
            current?.takeIf { enabled }?.let { durationLearner.suggestedEstimateMinutes(it.id, it.title) }
        }.flowOn(Dispatchers.Default)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), null)

    private val _draft = MutableStateFlow<TaskDetails?>(null)

    /** What the editor shows: the user's pending edits, or the stored task once loaded. */
    val draft: StateFlow<TaskDetails?> = _draft.asStateFlow()

    private var pendingSave: Job? = null

    /** Milestones of the project in the draft, open ones and the one already chosen. */
    @OptIn(ExperimentalCoroutinesApi::class)
    val milestones: StateFlow<List<ProjectMilestone>> =
        _draft
            .map { it?.projectId to it?.milestoneId }
            .distinctUntilChanged()
            .flatMapLatest { (projectId, chosen) ->
                if (projectId == null) {
                    flowOf(emptyList())
                } else {
                    projectDetails.observeMilestones(projectId).map { list ->
                        list.filter { !it.isReached || it.id == chosen }
                    }
                }
            }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    init {
        viewModelScope.launch { _draft.value = task.filterNotNull().first().details() }
    }

    fun update(details: TaskDetails, debounce: Boolean = false) {
        _draft.value = details
        pendingSave?.cancel()
        pendingSave =
            viewModelScope.launch {
                if (debounce) delay(SAVE_DEBOUNCE_MS)
                // A blank title is shown while typing but never stored: the last valid title stays.
                if (details.title.isNotBlank()) queue.reportFailure(repository.updateDetails(taskId, details))
            }
    }

    /** Saves a pending edit right away; the editor calls it when it closes. */
    fun flush() {
        customValues.flush()
        val details = _draft.value ?: return
        if (pendingSave?.isActive == true) update(details, debounce = false)
    }

    /** Copies the task as it is now into a new template. */
    fun saveAsTemplate(name: String, description: String) {
        flush()
        viewModelScope.launch {
            when (val outcome = templates.saveTask(taskId, name, description)) {
                is Outcome.Success -> {
                    queue.send(UserMessage(Res.string.template_saved))
                }

                is Outcome.Failure -> {
                    if (outcome.error is AppError.Validation) {
                        queue.send(UserMessage(Res.string.template_error_name))
                    } else {
                        queue.reportFailure(outcome)
                    }
                }
            }
        }
    }

    /** Completing goes through the same confirmation as the lists when prerequisites are open. */
    fun setState(state: TaskState) {
        val current = task.value
        if (state == TaskState.COMPLETED && current != null) return actions.complete(current)
        viewModelScope.launch { queue.reportFailure(repository.setState(taskId, state)) }
    }

    fun setRule(rule: RecurrenceRule, onSaved: () -> Unit) {
        viewModelScope.launch {
            when (val outcome = recurrence.setRule(taskId, rule)) {
                is Outcome.Success -> onSaved()
                is Outcome.Failure -> queue.send(UserMessage(Res.string.repeat_error))
            }
        }
    }

    fun stopRepeating() {
        viewModelScope.launch {
            val outcome = recurrence.stop(taskId)
            if (outcome is Outcome.Success) {
                queue.send(
                    UserMessage(Res.string.repeat_stopped),
                )
            } else {
                queue.reportFailure(outcome)
            }
        }
    }

    fun skipOccurrence() {
        viewModelScope.launch {
            val outcome = recurrence.skip(taskId)
            if (outcome is Outcome.Success) {
                queue.send(
                    UserMessage(Res.string.repeat_skipped),
                )
            } else {
                queue.reportFailure(outcome)
            }
        }
    }

    fun addPrerequisite(prerequisite: Task) {
        viewModelScope.launch {
            val outcome = dependencies.add(taskId, prerequisite.id)
            val error = (outcome as? Outcome.Failure)?.error
            if (error is AppError.Validation && error.field == SqlDependencyRepository.FIELD_CYCLE) {
                queue.send(UserMessage(Res.string.deps_cycle))
            } else {
                queue.reportFailure(outcome)
            }
        }
    }

    fun setDependencyKind(link: DependencyLink, kind: DependencyKind) {
        viewModelScope.launch { queue.reportFailure(dependencies.setKind(link.id, kind)) }
    }

    fun setDependencyOperator(operator: DependencyOperator) {
        viewModelScope.launch { queue.reportFailure(dependencies.setOperator(taskId, operator)) }
    }

    /** Replaces the nested dependency tree; null goes back to the flat prerequisites. */
    fun setDependencyTree(node: DependencyNode?) {
        viewModelScope.launch { dependencies.saveTree(taskId, node) }
    }

    fun removeDependency(link: DependencyLink) {
        viewModelScope.launch { queue.reportFailure(dependencies.remove(link.id)) }
    }

    fun delete(onDeleted: () -> Unit) {
        task.value?.let(actions::delete)
        onDeleted()
    }

    /** Makes this task top-level (only shown for subtasks). */
    fun makeIndependent() {
        task.value?.let(actions::makeIndependent)
    }

    /** Moves this task under [newParentId] (only shown for tasks without children). */
    fun moveUnder(newParentId: String) {
        task.value?.let { actions.moveUnder(it, newParentId) }
    }

    fun addChecklistItem(title: String) {
        viewModelScope.launch { queue.reportFailure(repository.addChecklistItem(taskId, title)) }
    }

    fun toggleChecklistItem(item: ChecklistItem) {
        viewModelScope.launch { queue.reportFailure(repository.setChecklistItemDone(item.id, !item.done)) }
    }

    fun renameChecklistItem(item: ChecklistItem, title: String) {
        viewModelScope.launch { queue.reportFailure(repository.renameChecklistItem(item.id, title)) }
    }

    fun deleteChecklistItem(item: ChecklistItem) {
        viewModelScope.launch { queue.reportFailure(repository.deleteChecklistItem(item.id)) }
    }

    fun deletePlace(placeId: String) {
        viewModelScope.launch { queue.reportFailure(placeRepository.deletePlace(placeId)) }
    }

    fun moveChecklistItem(item: ChecklistItem, offset: Int) {
        val items = checklist.value.toMutableList()
        val from = items.indexOfFirst { it.id == item.id }
        val to = from + offset
        if (from < 0 || to !in items.indices) return
        items.add(to, items.removeAt(from))
        viewModelScope.launch { queue.reportFailure(repository.reorderChecklist(taskId, items.map { it.id })) }
    }

    fun addSubtask(title: String) {
        if (title.isBlank()) return
        viewModelScope.launch { queue.reportFailure(repository.create(TaskDetails(title = title), parentId = taskId)) }
    }

    fun toggleSubtask(subtask: Task) = actions.toggleCompleted(subtask)

    fun toggleTag(tag: Label) {
        val current =
            task.value
                ?.tags
                .orEmpty()
                .map { it.id }
                .toSet()
        val wanted = if (tag.id in current) current - tag.id else current + tag.id
        viewModelScope.launch { queue.reportFailure(labels.setTaskTags(taskId, wanted)) }
    }

    /** Links the tag with this name, creating it when it does not exist yet. */
    fun addTag(name: String) {
        if (name.isBlank()) return
        viewModelScope.launch {
            when (val outcome = labels.tagNamed(name)) {
                is Outcome.Success -> {
                    val current =
                        task.value
                            ?.tags
                            .orEmpty()
                            .map { it.id }
                            .toSet()
                    queue.reportFailure(labels.setTaskTags(taskId, current + outcome.value))
                }

                is Outcome.Failure -> {
                    queue.reportFailure(outcome)
                }
            }
        }
    }

    private companion object {
        const val SAVE_DEBOUNCE_MS = 400L
    }
}
