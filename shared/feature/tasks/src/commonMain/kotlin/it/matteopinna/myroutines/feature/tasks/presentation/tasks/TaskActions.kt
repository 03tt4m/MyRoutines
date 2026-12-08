package it.matteopinna.myroutines.feature.tasks.presentation.tasks

import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.designsystem.component.MessageQueue
import it.matteopinna.myroutines.designsystem.component.UserMessage
import it.matteopinna.myroutines.feature.tasks.data.ParentCompletionSettings
import it.matteopinna.myroutines.feature.tasks.domain.DependencyRepository
import it.matteopinna.myroutines.feature.tasks.domain.GroupKey
import it.matteopinna.myroutines.feature.tasks.domain.Task
import it.matteopinna.myroutines.feature.tasks.domain.TaskRepository
import it.matteopinna.myroutines.feature.tasks.domain.TaskState
import it.matteopinna.myroutines.feature.tasks.resources.Res
import it.matteopinna.myroutines.feature.tasks.resources.tasks_deleted
import it.matteopinna.myroutines.feature.tasks.resources.tasks_parent_changed
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime

/** [at] is what the dialog starts from. */
data class DoneRequest(
    val task: Task,
    val at: LocalDateTime,
)

/** Completion and deletion with undo, shared by Tasks, Today, projects and the editor. */
class TaskActions(
    private val repository: TaskRepository,
    dependencies: DependencyRepository,
    parentCompletion: ParentCompletionSettings,
    private val queue: MessageQueue,
    private val scope: CoroutineScope,
    private val now: () -> LocalDateTime,
) {
    private val completion = TaskCompletionFlow(repository, dependencies, parentCompletion, queue, scope)
    private val moves = TaskMoveFlow(repository, queue, scope, completion::complete)

    val bypass: StateFlow<BypassRequest?> = completion.bypass
    val parentCompletionRequest: StateFlow<ParentCompletionRequest?> = completion.parentCompletionRequest
    val stateReasonRequest: StateFlow<StateReasonRequest?> = moves.stateReasonRequest

    private val doneRequest = MutableStateFlow<DoneRequest?>(null)

    /** A task planned for later was just done: when was it? */
    val doneEarly: StateFlow<DoneRequest?> = doneRequest

    /** Asks when a completed task was done, starting from [current] or now. */
    fun askWhenDone(task: Task, current: LocalDateTime? = null) {
        doneRequest.value = DoneRequest(task, current ?: now())
    }

    fun confirmDone(day: LocalDate, minute: Int?) {
        val request = doneRequest.value ?: return
        doneRequest.value = null
        scope.launch { queue.reportFailure(repository.recordDone(request.task.id, day, minute)) }
    }

    fun dismissDone() {
        doneRequest.value = null
    }

    fun toggleCompleted(task: Task) {
        if (task.isCompleted) completion.setState(task.id, TaskState.TODO) else complete(task)
    }

    /** Completes the task, asking first when it still waits for strict or recommended prerequisites. */
    fun complete(task: Task) {
        val planned = task.plannedDate
        if (planned != null && planned > now().date) askWhenDone(task)
        completion.complete(task)
    }

    fun confirmBypass(reason: String) = completion.confirmBypass(reason)

    fun dismissBypass() = completion.dismissBypass()

    fun confirmParentCompletion(completeChildren: Boolean) = completion.confirmParentCompletion(completeChildren)

    fun dismissParentCompletion() = completion.dismissParentCompletion()

    /** Board and Timeline: change the field represented by the target group, with undo. */
    fun move(task: Task, target: GroupKey) = moves.move(task, target)

    /** Timeline drag: moves the planned and due days together by [days], with undo. */
    fun shiftDates(task: Task, days: Int) = moves.shiftDates(task, days)

    /** Saves the state change with the optional reason, or without it when the user skipped. */
    fun confirmStateReason(reason: String) = moves.confirmStateReason(reason)

    fun dismissStateReason() = moves.dismissStateReason()

    fun delete(task: Task) {
        scope.launch {
            val outcome = repository.delete(task.id)
            if (outcome is Outcome.Success) {
                queue.send(UserMessage(Res.string.tasks_deleted, undo = { restore(task.id) }))
            } else {
                queue.reportFailure(outcome)
            }
        }
    }

    /** Makes a subtask a top-level task; undo puts it back under its old parent. */
    fun makeIndependent(task: Task) = reparent(task, null)

    /** Moves a task under [newParentId]; undo puts it back under its old parent. */
    fun moveUnder(task: Task, newParentId: String) = reparent(task, newParentId)

    private fun reparent(task: Task, parentId: String?) {
        val previous = task.parentId
        scope.launch {
            val outcome = repository.setParent(task.id, parentId)
            if (outcome is Outcome.Success) {
                queue.send(
                    UserMessage(
                        Res.string.tasks_parent_changed,
                        undo = { scope.launch { queue.reportFailure(repository.setParent(task.id, previous)) } },
                    ),
                )
            } else {
                queue.reportFailure(outcome)
            }
        }
    }

    private fun restore(id: String) {
        scope.launch { queue.reportFailure(repository.restore(id)) }
    }

    companion object {
        /** State history reason of a completion that ignored open prerequisites. */
        const val REASON_BYPASS = "BYPASS"

        /** States that ask for an optional reason in the state history (spec §3). */
        val REASON_STATES = setOf(TaskState.CANCELLED, TaskState.SUSPENDED, TaskState.ARCHIVED)
    }
}
