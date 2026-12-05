package it.matteopinna.myroutines.feature.tasks.presentation.tasks

import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.designsystem.component.MessageQueue
import it.matteopinna.myroutines.designsystem.component.UserMessage
import it.matteopinna.myroutines.feature.tasks.domain.GroupKey
import it.matteopinna.myroutines.feature.tasks.domain.Task
import it.matteopinna.myroutines.feature.tasks.domain.TaskMove
import it.matteopinna.myroutines.feature.tasks.domain.TaskRepository
import it.matteopinna.myroutines.feature.tasks.domain.TaskState
import it.matteopinna.myroutines.feature.tasks.domain.details
import it.matteopinna.myroutines.feature.tasks.domain.planMove
import it.matteopinna.myroutines.feature.tasks.domain.shiftedDates
import it.matteopinna.myroutines.feature.tasks.resources.Res
import it.matteopinna.myroutines.feature.tasks.resources.tasks_moved
import it.matteopinna.myroutines.feature.tasks.resources.tasks_rescheduled
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.StringResource

/** Board and Timeline moves, with their undo and the optional reason of some state changes. */
internal class TaskMoveFlow(
    private val repository: TaskRepository,
    private val queue: MessageQueue,
    private val scope: CoroutineScope,
    private val complete: (Task) -> Unit,
) {
    private val _stateReasonRequest = MutableStateFlow<StateReasonRequest?>(null)
    val stateReasonRequest: StateFlow<StateReasonRequest?> = _stateReasonRequest.asStateFlow()

    /** Board and Timeline: change the field represented by the target group, with undo. */
    fun move(task: Task, target: GroupKey) {
        when (val move = planMove(task, target)) {
            null -> {
                Unit
            }

            TaskMove.Complete -> {
                complete(task)
            }

            is TaskMove.ToState -> {
                if (move.state in TaskActions.REASON_STATES) {
                    _stateReasonRequest.value = StateReasonRequest(task, move.state)
                } else {
                    moveWithUndo(task) { repository.setState(task.id, move.state) }
                }
            }

            is TaskMove.ToFields -> {
                moveWithUndo(task) {
                    val updated = repository.updateDetails(task.id, move.details)
                    if (updated is Outcome.Success &&
                        move.reopen
                    ) {
                        repository.setState(task.id, TaskState.TODO)
                    } else {
                        updated
                    }
                }
            }
        }
    }

    /** Timeline drag: moves the planned and due days together by [days], with undo. */
    fun shiftDates(task: Task, days: Int) {
        val details = task.shiftedDates(days) ?: return
        moveWithUndo(task, Res.string.tasks_rescheduled) { repository.updateDetails(task.id, details) }
    }

    private fun moveWithUndo(
        task: Task,
        message: StringResource = Res.string.tasks_moved,
        write: suspend () -> Outcome<Unit>,
    ) {
        scope.launch {
            val outcome = write()
            if (outcome is Outcome.Success) {
                queue.send(UserMessage(message, undo = { putBack(task) }))
            } else {
                queue.reportFailure(outcome)
            }
        }
    }

    private fun putBack(task: Task) {
        scope.launch {
            val restored = repository.updateDetails(task.id, task.details())
            queue.reportFailure(if (restored is Outcome.Success) repository.setState(task.id, task.state) else restored)
        }
    }

    /** Saves the state change with the optional reason, or without it when the user skipped. */
    fun confirmStateReason(reason: String) {
        val request = _stateReasonRequest.value ?: return
        _stateReasonRequest.value = null
        val note = reason.trim()
        moveWithUndo(request.task) { repository.setState(request.task.id, request.state, note.ifEmpty { null }) }
    }

    fun dismissStateReason() {
        _stateReasonRequest.value = null
    }
}
