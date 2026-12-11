package it.matteopinna.myroutines.feature.tasks.presentation.editor

import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.designsystem.component.MessageQueue
import it.matteopinna.myroutines.feature.tasks.domain.Label
import it.matteopinna.myroutines.feature.tasks.domain.LabelRepository
import it.matteopinna.myroutines.feature.tasks.domain.Task
import it.matteopinna.myroutines.feature.tasks.domain.TaskDetails
import it.matteopinna.myroutines.feature.tasks.domain.TaskRepository
import it.matteopinna.myroutines.feature.tasks.presentation.fields.CustomValues
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** The draft behind "Salva" and "Annulla" for one task. */
internal class TaskForm(
    private val taskId: String,
    private val repository: TaskRepository,
    private val labels: LabelRepository,
    private val customValues: CustomValues,
    private val task: StateFlow<Task?>,
    private val queue: MessageQueue,
    private val scope: CoroutineScope,
) {
    private val mutableDraft = MutableStateFlow<TaskDraft?>(null)
    private val original = MutableStateFlow<TaskDraft?>(null)
    val draft: StateFlow<TaskDraft?> = mutableDraft
    val dirty: StateFlow<Boolean> =
        combine(mutableDraft, original, customValues.draft) { draft, start, fields ->
            draft != start || fields.isNotEmpty()
        }.stateIn(scope, SharingStarted.Eagerly, false)
    private var saving = false

    fun start() {
        val stored = task.value ?: return
        customValues.discard()
        original.value = stored.draft()
        mutableDraft.value = original.value
    }

    fun update(details: TaskDetails) = mutableDraft.update { it?.copy(details = details) }

    fun toggleTag(tag: Label) =
        mutableDraft.update {
            it?.copy(tagIds = if (tag.id in it.tagIds) it.tagIds - tag.id else it.tagIds + tag.id)
        }

    fun addTag(name: String) {
        if (name.isBlank()) return
        scope.launch {
            when (val outcome = labels.tagNamed(name)) {
                is Outcome.Success -> mutableDraft.update { it?.copy(tagIds = it.tagIds + outcome.value) }
                is Outcome.Failure -> queue.reportFailure(outcome)
            }
        }
    }

    fun discard() {
        customValues.discard()
        mutableDraft.value = null
        original.value = null
    }

    /** Writes only what changed, so an untouched form does not overwrite a newer copy from another device. */
    fun save(onSaved: () -> Unit) {
        val current = mutableDraft.value ?: return
        val stored = task.value ?: return
        if (saving || !current.canSave(stored)) return
        saving = true
        scope.launch {
            val start = original.value
            val details =
                if (current.details == start?.details) {
                    Outcome.Success(Unit)
                } else {
                    repository.updateDetails(taskId, current.details)
                }
            if (details is Outcome.Failure) {
                queue.reportFailure(details)
            } else {
                if (current.tagIds != start?.tagIds) {
                    queue.reportFailure(labels.setTaskTags(taskId, current.tagIds))
                }
                customValues.commit()
                discard()
                onSaved()
            }
            saving = false
        }
    }

    /** Puts the fields and tags of [draft] back, to undo a save. */
    suspend fun restore(draft: TaskDraft): Outcome<*> {
        val details = repository.updateDetails(taskId, draft.details)
        return if (details is Outcome.Success) labels.setTaskTags(taskId, draft.tagIds) else details
    }
}
