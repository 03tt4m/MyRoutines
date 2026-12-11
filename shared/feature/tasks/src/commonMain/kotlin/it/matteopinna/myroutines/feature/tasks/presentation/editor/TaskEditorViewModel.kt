package it.matteopinna.myroutines.feature.tasks.presentation.editor

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.core.time.ZoneProvider
import it.matteopinna.myroutines.core.time.today
import it.matteopinna.myroutines.database.Place
import it.matteopinna.myroutines.database.PlaceRepository
import it.matteopinna.myroutines.database.ledger.TaskDurationLearner
import it.matteopinna.myroutines.database.trash.Trash
import it.matteopinna.myroutines.database.trash.TrashItem
import it.matteopinna.myroutines.database.trash.TrashKind
import it.matteopinna.myroutines.designsystem.component.MessageQueue
import it.matteopinna.myroutines.feature.tasks.data.ParentCompletionSettings
import it.matteopinna.myroutines.feature.tasks.domain.ChecklistItem
import it.matteopinna.myroutines.feature.tasks.domain.CustomField
import it.matteopinna.myroutines.feature.tasks.domain.CustomFieldRepository
import it.matteopinna.myroutines.feature.tasks.domain.DependencyNode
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
import it.matteopinna.myroutines.feature.tasks.presentation.fields.CustomValues
import it.matteopinna.myroutines.feature.tasks.presentation.inbox.STOP_TIMEOUT_MS
import it.matteopinna.myroutines.feature.tasks.presentation.tasks.TaskActions
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock

/**
 * One task. Its fields and tags are edited in a form saved with "Salva"; state, checklist, subtasks,
 * repetition and prerequisites are actions on the task page and are saved as they happen.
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
    private val trash: Trash? = null,
) : ViewModel() {
    private val queue = MessageQueue()
    val messages = queue.messages
    internal val zone get() = zones.current()
    internal val actions =
        TaskActions(repository, dependencies, parentCompletion, queue, viewModelScope) {
            clock.now().toLocalDateTime(zones.current())
        }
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
    internal val recurrenceActions = TaskRecurrenceActions(taskId, recurrence, queue, viewModelScope)
    internal val dependencyActions = TaskDependencyActions(taskId, dependencies, queue, viewModelScope)
    internal val contentActions =
        TaskContentActions(taskId, repository, labels, streams.task, queue, viewModelScope)

    val task: StateFlow<Task?> = streams.task
    val subtasks: StateFlow<List<Task>> = streams.subtasks
    val checklist: StateFlow<List<ChecklistItem>> = streams.checklist
    internal val checklistActions = TaskChecklistActions(taskId, repository, queue, viewModelScope)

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

    private val form = TaskForm(taskId, repository, labels, customValues, streams.task, queue, viewModelScope)

    internal val seriesSave =
        TaskSeriesSave(taskId, recurrence, form, queue, viewModelScope) { draft ->
            val details = repository.updateDetails(taskId, draft.details)
            if (details is Outcome.Success) labels.setTaskTags(taskId, draft.tagIds) else details
        }

    internal val quickCreate =
        TaskQuickCreate(projectRepository, labels, placeRepository, form, queue, viewModelScope)

    /** The form being edited, or null while the task is only shown. */
    val draft: StateFlow<TaskDraft?> = form.draft

    /** True when leaving the form would lose something. */
    val dirty: StateFlow<Boolean> = form.dirty

    /** Milestones of the project in the draft, open ones and the one already chosen. */
    val milestones: StateFlow<List<ProjectMilestone>> =
        projectDetails
            .followDraft(form.draft.map { it?.details })
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    fun startEdit() = form.start()

    fun update(details: TaskDetails) = form.update(details)

    fun toggleTag(tag: Label) = form.toggleTag(tag)

    /** Puts the tag with this name in the form, creating it when it does not exist yet. */
    fun addTag(name: String) = form.addTag(name)

    fun discard() = form.discard()

    fun save(onSaved: () -> Unit) = seriesSave.save(task.value, rule.value != null, onSaved)

    /** Copies the task as it is now into a new template. */
    fun saveAsTemplate(name: String, description: String) {
        viewModelScope.launch {
            queue.saveTaskTemplate(templates, taskId, name, description)
        }
    }

    /** Completing goes through the same confirmation as the lists when prerequisites are open. */
    fun setState(state: TaskState) {
        val current = task.value
        if (state == TaskState.COMPLETED && current != null) return actions.complete(current)
        viewModelScope.launch { queue.reportFailure(repository.setState(taskId, state)) }
    }

    /** Throws away a task nobody has saved yet: gone for good, not in the Trash. */
    fun discardNew(onDone: () -> Unit) {
        viewModelScope.launch {
            val removed = trash?.purge(listOf(TrashItem(TrashKind.TASK, taskId, "", 0)))
            // Without the Trash (tests) or if it fails, the ordinary delete still removes it from sight.
            if (removed == null || removed is Outcome.Failure) task.value?.let(actions::delete)
            onDone()
        }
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
}
