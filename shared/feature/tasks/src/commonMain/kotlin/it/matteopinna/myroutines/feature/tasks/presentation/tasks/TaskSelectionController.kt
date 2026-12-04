package it.matteopinna.myroutines.feature.tasks.presentation.tasks

import it.matteopinna.myroutines.designsystem.component.Selection
import it.matteopinna.myroutines.feature.tasks.domain.BatchAction
import it.matteopinna.myroutines.feature.tasks.domain.BatchPreview
import it.matteopinna.myroutines.feature.tasks.domain.Task
import it.matteopinna.myroutines.feature.tasks.domain.previewBatch
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

/** The selected tasks and the batch waiting for confirmation. */
internal class TaskSelectionController(
    private val runner: TaskBatchRunner,
) {
    val selection = MutableStateFlow(Selection.NONE)
    val preview = MutableStateFlow<BatchPreview?>(null)

    fun enter() {
        selection.value = selection.value.enter()
    }

    fun toggle(task: Task) {
        selection.value = selection.value.toggle(task.id)
    }

    fun selectAll(visible: List<Task>) {
        selection.value = Selection.NONE.selectAll(visible.map { it.id })
    }

    /** Empties the selection; a pending batch stays. */
    fun reset() {
        selection.value = Selection.NONE
    }

    fun clear() {
        reset()
        preview.value = null
    }

    /** Shows what [action] would do to [selected] and waits for the user to confirm. */
    fun request(action: BatchAction, selected: List<Task>) {
        if (selected.isNotEmpty()) preview.value = previewBatch(action, selected)
    }

    fun dismiss() {
        preview.value = null
    }

    fun confirm() {
        val pending = preview.value ?: return
        preview.value = null
        runner.run(pending)
        reset()
    }
}
