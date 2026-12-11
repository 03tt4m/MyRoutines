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

    fun save(task: Task?, repeats: Boolean, onSaved: () -> Unit) {
        if (!repeats || task?.state?.isOpen != true || !form.dirty.value) return form.save(onSaved)
        pending = onSaved
        mutableAsking.value = true
    }

    fun cancel() {
        mutableAsking.value = false
    }

    fun confirm(reach: SeriesReach) {
        mutableAsking.value = false
        scope.launch {
            val before = recurrence.snapshot(taskId)
            form.save {
                scope.launch {
                    before?.let { queue.reportFailure(recurrence.applyEdit(taskId, it, reach)) }
                    pending()
                }
            }
        }
    }
}
