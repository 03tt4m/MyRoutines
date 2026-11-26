package it.matteopinna.myroutines.feature.tasks.presentation.editor

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.core.time.today
import it.matteopinna.myroutines.designsystem.component.MessageQueue
import it.matteopinna.myroutines.feature.tasks.domain.ChecklistItem
import it.matteopinna.myroutines.feature.tasks.domain.Label
import it.matteopinna.myroutines.feature.tasks.domain.LabelRepository
import it.matteopinna.myroutines.feature.tasks.domain.Project
import it.matteopinna.myroutines.feature.tasks.domain.ProjectRepository
import it.matteopinna.myroutines.feature.tasks.domain.Task
import it.matteopinna.myroutines.feature.tasks.domain.TaskDetails
import it.matteopinna.myroutines.feature.tasks.domain.TaskRepository
import it.matteopinna.myroutines.feature.tasks.domain.TaskState
import it.matteopinna.myroutines.feature.tasks.domain.details
import it.matteopinna.myroutines.feature.tasks.presentation.inbox.STOP_TIMEOUT_MS
import it.matteopinna.myroutines.feature.tasks.presentation.tasks.TaskActions
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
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
) : ViewModel() {
    private val queue = MessageQueue()
    val messages = queue.messages
    private val actions = TaskActions(repository, queue, viewModelScope)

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

    private val _draft = MutableStateFlow<TaskDetails?>(null)

    /** What the editor shows: the user's pending edits, or the stored task once loaded. */
    val draft: StateFlow<TaskDetails?> = _draft.asStateFlow()

    private var pendingSave: Job? = null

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
        val details = _draft.value ?: return
        if (pendingSave?.isActive == true) update(details, debounce = false)
    }

    fun setState(state: TaskState) {
        viewModelScope.launch { queue.reportFailure(repository.setState(taskId, state)) }
    }

    fun delete(onDeleted: () -> Unit) {
        task.value?.let(actions::delete)
        onDeleted()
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
