package it.matteopinna.myroutines.feature.tasks.presentation.editor

import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.designsystem.component.MessageQueue
import it.matteopinna.myroutines.feature.tasks.domain.TaskRepository
import it.matteopinna.myroutines.feature.tasks.presentation.checklists.ChecklistEvents
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/** The checklist of one task, saved as it changes. */
internal class TaskChecklistActions(
    private val taskId: String,
    private val repository: TaskRepository,
    private val queue: MessageQueue,
    private val scope: CoroutineScope,
) {
    val events =
        ChecklistEvents(
            onAdd = { title, parentId, section ->
                save { repository.addChecklistItem(taskId, title, parentId, section) }
            },
            onToggle = { id, done -> save { repository.setChecklistItemDone(id, done) } },
            onRename = { id, title -> save { repository.renameChecklistItem(id, title) } },
            onDelete = { id -> save { repository.deleteChecklistItem(id) } },
            onArrange = { places -> save { repository.arrangeChecklist(taskId, places) } },
            onReset = { save { repository.resetChecklist(taskId) } },
        )

    private fun save(change: suspend () -> Outcome<Unit>) {
        scope.launch { queue.reportFailure(change()) }
    }
}
