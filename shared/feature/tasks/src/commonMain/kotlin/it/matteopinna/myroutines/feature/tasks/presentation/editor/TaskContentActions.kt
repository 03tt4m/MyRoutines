package it.matteopinna.myroutines.feature.tasks.presentation.editor

import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.designsystem.component.MessageQueue
import it.matteopinna.myroutines.feature.tasks.domain.ChecklistItem
import it.matteopinna.myroutines.feature.tasks.domain.Label
import it.matteopinna.myroutines.feature.tasks.domain.LabelRepository
import it.matteopinna.myroutines.feature.tasks.domain.Task
import it.matteopinna.myroutines.feature.tasks.domain.TaskDetails
import it.matteopinna.myroutines.feature.tasks.domain.TaskRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

/** Checklist, new subtasks and tags of one task. */
internal class TaskContentActions(
    private val taskId: String,
    private val repository: TaskRepository,
    private val labels: LabelRepository,
    private val task: StateFlow<Task?>,
    private val checklist: StateFlow<List<ChecklistItem>>,
    private val queue: MessageQueue,
    private val scope: CoroutineScope,
) {
    fun addChecklistItem(title: String) {
        scope.launch { queue.reportFailure(repository.addChecklistItem(taskId, title)) }
    }

    fun toggleChecklistItem(item: ChecklistItem) {
        scope.launch { queue.reportFailure(repository.setChecklistItemDone(item.id, !item.done)) }
    }

    fun renameChecklistItem(item: ChecklistItem, title: String) {
        scope.launch { queue.reportFailure(repository.renameChecklistItem(item.id, title)) }
    }

    fun deleteChecklistItem(item: ChecklistItem) {
        scope.launch { queue.reportFailure(repository.deleteChecklistItem(item.id)) }
    }

    fun moveChecklistItem(item: ChecklistItem, offset: Int) {
        val items = checklist.value.toMutableList()
        val from = items.indexOfFirst { it.id == item.id }
        val to = from + offset
        if (from < 0 || to !in items.indices) return
        items.add(to, items.removeAt(from))
        scope.launch { queue.reportFailure(repository.reorderChecklist(taskId, items.map { it.id })) }
    }

    fun addSubtask(title: String) {
        if (title.isBlank()) return
        scope.launch { queue.reportFailure(repository.create(TaskDetails(title = title), parentId = taskId)) }
    }

    fun toggleTag(tag: Label) {
        val current =
            task.value
                ?.tags
                .orEmpty()
                .map { it.id }
                .toSet()
        val wanted = if (tag.id in current) current - tag.id else current + tag.id
        scope.launch { queue.reportFailure(labels.setTaskTags(taskId, wanted)) }
    }

    /** Links the tag with this name, creating it when it does not exist yet. */
    fun addTag(name: String) {
        if (name.isBlank()) return
        scope.launch {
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
}
