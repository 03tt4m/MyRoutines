package it.matteopinna.myroutines.feature.tasks.presentation.editor

import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.core.task.SeriesReach
import it.matteopinna.myroutines.designsystem.component.MessageQueue
import it.matteopinna.myroutines.designsystem.component.UserMessage
import it.matteopinna.myroutines.feature.tasks.domain.RecurrenceRepository
import it.matteopinna.myroutines.feature.tasks.domain.Task
import it.matteopinna.myroutines.feature.tasks.resources.Res
import it.matteopinna.myroutines.feature.tasks.resources.series_saved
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
    /** Puts the fields of the task back as they were, for the undo. */
    private val restoreFields: suspend (TaskDraft) -> Outcome<*>,
) {
    private val mutableAsking = MutableStateFlow(false)
    val asking: StateFlow<Boolean> = mutableAsking
    private var pending: () -> Unit = {}
    private var current: Task? = null

    fun save(task: Task?, repeats: Boolean, onSaved: () -> Unit) {
        if (!repeats || task?.state?.isOpen != true || !form.dirty.value) return form.save(onSaved)
        scope.launch {
            if (recurrence.isNewSeries(taskId)) {
                // A series just made has no past to protect: the day chosen is where it starts, nothing is asked.
                form.save {
                    scope.launch {
                        queue.reportFailure(recurrence.restartIfNew(taskId))
                        onSaved()
                    }
                }
            } else {
                pending = onSaved
                current = task
                mutableAsking.value = true
            }
        }
    }

    fun cancel() {
        mutableAsking.value = false
    }

    /** The change can be taken back: the fields as they were, and the occurrences it reached. */
    private fun announce(previous: TaskDraft?, captured: String?) {
        queue.send(
            UserMessage(Res.string.series_saved) {
                scope.launch {
                    previous?.let { queue.reportFailure(restoreFields(it)) }
                    captured?.let { queue.reportFailure(recurrence.restore(it)) }
                }
            },
        )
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
            val captured = recurrence.capture(taskId)
            val shown = current
            val previous = shown?.draft()
            form.save {
                scope.launch {
                    before?.let { queue.reportFailure(recurrence.applyEdit(taskId, it, reach)) }
                    shown?.let {
                        queue.reportFailure(recurrence.moveDays(taskId, it.plannedDate, it.dueDate, reach))
                    }
                    announce(previous, captured)
                    pending()
                }
            }
        }
    }
}
