package it.matteopinna.myroutines.feature.tasks.presentation.editor

import it.matteopinna.myroutines.database.Place
import it.matteopinna.myroutines.database.PlaceRepository
import it.matteopinna.myroutines.database.ledger.TaskDurationLearner
import it.matteopinna.myroutines.feature.tasks.domain.ChecklistItem
import it.matteopinna.myroutines.feature.tasks.domain.CustomField
import it.matteopinna.myroutines.feature.tasks.domain.CustomFieldRepository
import it.matteopinna.myroutines.feature.tasks.domain.DependencyNode
import it.matteopinna.myroutines.feature.tasks.domain.DependencyRepository
import it.matteopinna.myroutines.feature.tasks.domain.FieldScope
import it.matteopinna.myroutines.feature.tasks.domain.Label
import it.matteopinna.myroutines.feature.tasks.domain.LabelRepository
import it.matteopinna.myroutines.feature.tasks.domain.Project
import it.matteopinna.myroutines.feature.tasks.domain.ProjectCatalog
import it.matteopinna.myroutines.feature.tasks.domain.RecurrenceRepository
import it.matteopinna.myroutines.feature.tasks.domain.RecurrenceRule
import it.matteopinna.myroutines.feature.tasks.domain.StateHistoryEntry
import it.matteopinna.myroutines.feature.tasks.domain.Task
import it.matteopinna.myroutines.feature.tasks.domain.TaskDependencies
import it.matteopinna.myroutines.feature.tasks.domain.TaskRepository
import it.matteopinna.myroutines.feature.tasks.presentation.inbox.STOP_TIMEOUT_MS
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn

/** Everything the editor reads about one task and about what it can be linked to. */
internal class TaskEditorStreams(
    taskId: String,
    repository: TaskRepository,
    projectRepository: ProjectCatalog,
    labels: LabelRepository,
    dependencies: DependencyRepository,
    recurrence: RecurrenceRepository,
    fields: CustomFieldRepository,
    placeRepository: PlaceRepository,
    durationLearner: TaskDurationLearner,
    scope: CoroutineScope,
) {
    val task: StateFlow<Task?> =
        repository
            .observeTask(taskId)
            .stateIn(scope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), null)

    val subtasks: StateFlow<List<Task>> =
        repository
            .observeSubtasks(taskId)
            .stateIn(scope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val checklist: StateFlow<List<ChecklistItem>> =
        repository
            .observeChecklist(taskId)
            .stateIn(scope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    /** Open projects, plus the task's own project even if closed, so the selector can show it. */
    val projects: StateFlow<List<Project>> =
        combine(projectRepository.observeAll(), task) { all, current ->
            all.filter { it.state.isOpen || it.id == current?.projectId }
        }.stateIn(scope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val categories: StateFlow<List<Label>> =
        labels.observeCategories().stateIn(scope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val tags: StateFlow<List<Label>> =
        labels.observeTags().stateIn(scope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val rule: StateFlow<RecurrenceRule?> =
        recurrence.observeRule(taskId).stateIn(scope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), null)

    val links: StateFlow<TaskDependencies> =
        dependencies
            .observe(taskId)
            .stateIn(scope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), TaskDependencies())

    /** The nested dependency tree, or null when the task uses the flat prerequisites (ADR 0006). */
    val tree: StateFlow<DependencyNode?> =
        dependencies
            .observeTree(taskId)
            .stateIn(scope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), null)

    /** Custom fields of tasks, for the "field" trigger condition. */
    val customFields: StateFlow<List<CustomField>> =
        fields
            .observeFields(FieldScope.TASK)
            .stateIn(scope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    /** Open tasks this one could wait for: not itself and not those it already waits for. */
    val prerequisiteCandidates: StateFlow<List<Task>> =
        combine(repository.observeTopLevel(), links) { all, current ->
            val linked = current.prerequisites.map { it.taskId }.toSet()
            all.filter { it.state.isOpen && it.id != taskId && it.id !in linked }
        }.stateIn(scope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    /** Open top-level tasks this one could be moved under: not itself and not its descendants. */
    val parentCandidates: StateFlow<List<Task>> =
        combine(repository.observeTopLevel(), subtasks) { all, children ->
            val descendants = children.map { it.id }.toSet()
            all.filter { it.state.isOpen && it.id != taskId && it.id !in descendants }
        }.stateIn(scope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    /** Places available for the task location selectors (spec §3 punto 25 Luoghi). */
    val places: StateFlow<List<Place>> =
        placeRepository.observeAllPlaces().stateIn(
            scope,
            SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            emptyList(),
        )

    /** State transitions of this task, oldest first, with the optional reason (spec §3 States). */
    val stateHistory: StateFlow<List<StateHistoryEntry>> =
        repository
            .observeStateHistory(taskId)
            .stateIn(scope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    /** Suggested estimate in minutes, learned from the Activity Ledger (B3 part 1, spec §7). */
    val suggestedEstimateMinutes: StateFlow<Int?> =
        combine(task, durationLearner.observeEnabled()) { current, enabled ->
            current?.takeIf { enabled }?.let { durationLearner.suggestedEstimateMinutes(it.id, it.title) }
        }.flowOn(Dispatchers.Default)
            .stateIn(scope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), null)
}
