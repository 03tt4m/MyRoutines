package it.matteopinna.myroutines.feature.tasks.presentation.editor

import it.matteopinna.myroutines.core.task.SeriesReach
import it.matteopinna.myroutines.designsystem.component.MessageQueue
import it.matteopinna.myroutines.feature.tasks.domain.RecurrenceRepository
import it.matteopinna.myroutines.feature.tasks.domain.Task
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

/** "Salva" on a repeating task first asks which occurrences take the change. */
internal class TaskSeriesSave(
    private val taskId: String,
    private val recurrence: RecurrenceRepository,
    private val form: TaskForm,
    private val queue: MessageQueue,
    private val scope: CoroutineScope,
) {
    private val mutableAsking = MutableStateFlow(false)
    val asking: StateFlow<Boolean> = mutableAsking
    private var pending: () -> Unit = {}
    private var current: Task? = null

    fun save(task: Task?, repeats: Boolean, onSaved: () -> Unit) {
        if (!repeats || task?.state?.isOpen != true || !form.dirty.value) return form.save(onSaved)
        pending = onSaved
        current = task
        mutableAsking.value = true
    }

    fun cancel() {
        mutableAsking.value = false
    }

    /** Deletes the occurrences [reach] covers, then leaves the page. */
    fun delete(reach: SeriesReach, onDeleted: () -> Unit) {
        scope.launch {
            queue.reportFailure(recurrence.delete(taskId, reach))
            onDeleted()
        }
    }

    fun confirm(reach: SeriesReach) {
        mutableAsking.value = false
        scope.launch {
            val before = recurrence.snapshot(taskId)
            val shown = current
            form.save {
                scope.launch {
                    before?.let { queue.reportFailure(recurrence.applyEdit(taskId, it, reach)) }
                    shown?.let {
                        queue.reportFailure(recurrence.moveDays(taskId, it.plannedDate, it.dueDate, reach))
                    }
                    pending()
                }
            }
        }
    }
}
