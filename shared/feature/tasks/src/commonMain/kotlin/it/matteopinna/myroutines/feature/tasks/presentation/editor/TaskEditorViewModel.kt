package it.matteopinna.myroutines.feature.tasks.presentation.editor

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import it.matteopinna.myroutines.core.error.AppError
import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.core.time.ZoneProvider
import it.matteopinna.myroutines.core.time.today
import it.matteopinna.myroutines.database.Place
import it.matteopinna.myroutines.database.PlaceRepository
import it.matteopinna.myroutines.database.ledger.TaskDurationLearner
import it.matteopinna.myroutines.designsystem.component.MessageQueue
import it.matteopinna.myroutines.designsystem.component.UserMessage
import it.matteopinna.myroutines.feature.tasks.data.ParentCompletionSettings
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
import it.matteopinna.myroutines.feature.tasks.domain.MilestoneSource
import it.matteopinna.myroutines.feature.tasks.domain.Project
import it.matteopinna.myroutines.feature.tasks.domain.ProjectCatalog
import it.matteopinna.myroutines.feature.tasks.domain.ProjectMilestone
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
import it.matteopinna.myroutines.feature.tasks.domain.storableOver
import it.matteopinna.myroutines.feature.tasks.presentation.fields.CustomValues
import it.matteopinna.myroutines.feature.tasks.presentation.inbox.STOP_TIMEOUT_MS
import it.matteopinna.myroutines.feature.tasks.presentation.tasks.TaskActions
import it.matteopinna.myroutines.feature.tasks.resources.Res
import it.matteopinna.myroutines.feature.tasks.resources.template_error_name
import it.matteopinna.myroutines.feature.tasks.resources.template_saved
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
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
    private val zones: ZoneProvider,
    projectRepository: ProjectCatalog,
    labels: LabelRepository,
    dependencies: DependencyRepository,
    recurrence: RecurrenceRepository,
    projectDetails: MilestoneSource,
    fields: CustomFieldRepository,
    private val templates: TemplateRepository,
    placeRepository: PlaceRepository,
    private val parentCompletion: ParentCompletionSettings,
    durationLearner: TaskDurationLearner,
) : ViewModel() {
    private val queue = MessageQueue()
    val messages = queue.messages
    internal val actions = TaskActions(repository, dependencies, parentCompletion, queue, viewModelScope)
    internal val customValues = CustomValues(fields, taskId, FieldScope.TASK, queue, viewModelScope)

    val today: LocalDate = clock.today(zones.current())

    private val streams =
        TaskEditorStreams(
            taskId,
            repository,
            projectRepository,
            labels,
            dependencies,
            recurrence,
            fields,
            placeRepository,
            durationLearner,
            viewModelScope,
        )
    private val recurrenceActions = TaskRecurrenceActions(taskId, recurrence, queue, viewModelScope)
    private val dependencyActions = TaskDependencyActions(taskId, dependencies, queue, viewModelScope)
    private val contentActions =
        TaskContentActions(taskId, repository, labels, streams.task, streams.checklist, queue, viewModelScope)

    val task: StateFlow<Task?> = streams.task
    val subtasks: StateFlow<List<Task>> = streams.subtasks
    val checklist: StateFlow<List<ChecklistItem>> = streams.checklist

    /** Open projects, plus the task's own project even if closed, so the selector can show it. */
    val projects: StateFlow<List<Project>> = streams.projects
    val categories: StateFlow<List<Label>> = streams.categories
    val tags: StateFlow<List<Label>> = streams.tags
    val rule: StateFlow<RecurrenceRule?> = streams.rule
    val links: StateFlow<TaskDependencies> = streams.links

    /** The nested dependency tree, or null when the task uses the flat prerequisites (ADR 0006). */
    val tree: StateFlow<DependencyNode?> = streams.tree

    /** Custom fields of tasks, for the "field" trigger condition. */
    val customFields: StateFlow<List<CustomField>> = streams.customFields

    /** Open tasks this one could wait for: not itself and not those it already waits for. */
    val prerequisiteCandidates: StateFlow<List<Task>> = streams.prerequisiteCandidates

    /** Open top-level tasks this one could be moved under: not itself and not its descendants. */
    val parentCandidates: StateFlow<List<Task>> = streams.parentCandidates

    /** Places available for the task location selectors (spec §3 punto 25 Luoghi). */
    val places: StateFlow<List<Place>> = streams.places

    /** State transitions of this task, oldest first, with the optional reason (spec §3 States). */
    val stateHistory: StateFlow<List<StateHistoryEntry>> = streams.stateHistory

    /** Suggested estimate in minutes, learned from the Activity Ledger (B3 part 1, spec §7). */
    val suggestedEstimateMinutes: StateFlow<Int?> = streams.suggestedEstimateMinutes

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
                if (details.title.isBlank()) return@launch
                // The same for fields that contradict each other while being changed (see [storableOver]).
                val storable = task.value?.let(details::storableOver) ?: details
                queue.reportFailure(repository.updateDetails(taskId, storable))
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

    fun setRule(rule: RecurrenceRule, onSaved: () -> Unit) = recurrenceActions.setRule(rule, onSaved)

    fun stopRepeating() = recurrenceActions.stopRepeating()

    fun skipOccurrence() = recurrenceActions.skipOccurrence()

    fun addPrerequisite(prerequisite: Task) = dependencyActions.addPrerequisite(prerequisite)

    fun setDependencyKind(link: DependencyLink, kind: DependencyKind) = dependencyActions.setDependencyKind(link, kind)

    fun setDependencyOperator(operator: DependencyOperator) = dependencyActions.setDependencyOperator(operator)

    /** Replaces the nested dependency tree; null goes back to the flat prerequisites. */
    fun setDependencyTree(node: DependencyNode?) = dependencyActions.setDependencyTree(node)

    fun removeDependency(link: DependencyLink) = dependencyActions.removeDependency(link)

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

    fun addChecklistItem(title: String) = contentActions.addChecklistItem(title)

    fun toggleChecklistItem(item: ChecklistItem) = contentActions.toggleChecklistItem(item)

    fun renameChecklistItem(item: ChecklistItem, title: String) = contentActions.renameChecklistItem(item, title)

    fun deleteChecklistItem(item: ChecklistItem) = contentActions.deleteChecklistItem(item)

    fun moveChecklistItem(item: ChecklistItem, offset: Int) = contentActions.moveChecklistItem(item, offset)

    fun addSubtask(title: String) = contentActions.addSubtask(title)

    fun toggleSubtask(subtask: Task) = actions.toggleCompleted(subtask)

    fun toggleTag(tag: Label) = contentActions.toggleTag(tag)

    /** Links the tag with this name, creating it when it does not exist yet. */
    fun addTag(name: String) = contentActions.addTag(name)

    private companion object {
        const val SAVE_DEBOUNCE_MS = 400L
    }
}
