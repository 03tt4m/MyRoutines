package it.matteopinna.myroutines.feature.tasks.presentation.tasks

import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.designsystem.component.MessageQueue
import it.matteopinna.myroutines.designsystem.component.UserMessage
import it.matteopinna.myroutines.feature.tasks.data.ParentCompletionSettings
import it.matteopinna.myroutines.feature.tasks.domain.DependencyKind
import it.matteopinna.myroutines.feature.tasks.domain.DependencyRepository
import it.matteopinna.myroutines.feature.tasks.domain.GroupKey
import it.matteopinna.myroutines.feature.tasks.domain.ParentCompletion
import it.matteopinna.myroutines.feature.tasks.domain.Task
import it.matteopinna.myroutines.feature.tasks.domain.TaskMove
import it.matteopinna.myroutines.feature.tasks.domain.TaskRepository
import it.matteopinna.myroutines.feature.tasks.domain.TaskState
import it.matteopinna.myroutines.feature.tasks.domain.details
import it.matteopinna.myroutines.feature.tasks.domain.needsBypass
import it.matteopinna.myroutines.feature.tasks.domain.planMove
import it.matteopinna.myroutines.feature.tasks.domain.shiftedDates
import it.matteopinna.myroutines.feature.tasks.resources.Res
import it.matteopinna.myroutines.feature.tasks.resources.tasks_completed
import it.matteopinna.myroutines.feature.tasks.resources.tasks_deleted
import it.matteopinna.myroutines.feature.tasks.resources.tasks_moved
import it.matteopinna.myroutines.feature.tasks.resources.tasks_parent_changed
import it.matteopinna.myroutines.feature.tasks.resources.tasks_rescheduled
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.StringResource

/** Completing a task whose prerequisites are still open: the user confirms, and may say why (spec §3). */
data class BypassRequest(
    val task: Task,
    val strict: Boolean,
    val waitingFor: List<String>,
)

/** Completing a task with open subtasks, when the setting is "ask": the user chooses (spec §3). */
data class ParentCompletionRequest(
    val task: Task,
    val reason: String?,
)

/** Changing a task to CANCELLED, SUSPENDED or ARCHIVED: the user may give a reason (spec §3). */
data class StateReasonRequest(
    val task: Task,
    val state: TaskState,
)

/** Completion and deletion with undo, shared by Tasks, Today, projects and the editor. */
internal class TaskActions(
    private val repository: TaskRepository,
    private val dependencies: DependencyRepository,
    private val parentCompletion: ParentCompletionSettings,
    private val queue: MessageQueue,
    private val scope: CoroutineScope,
) {
    private val _bypass = MutableStateFlow<BypassRequest?>(null)
    val bypass: StateFlow<BypassRequest?> = _bypass.asStateFlow()

    private val _parentCompletionRequest = MutableStateFlow<ParentCompletionRequest?>(null)
    val parentCompletionRequest: StateFlow<ParentCompletionRequest?> = _parentCompletionRequest.asStateFlow()

    private val _stateReasonRequest = MutableStateFlow<StateReasonRequest?>(null)
    val stateReasonRequest: StateFlow<StateReasonRequest?> = _stateReasonRequest.asStateFlow()

    fun toggleCompleted(task: Task) {
        if (task.isCompleted) setState(task.id, TaskState.TODO) else complete(task)
    }

    /** Completes the task, asking first when it still waits for strict or recommended prerequisites. */
    fun complete(task: Task) {
        if (!task.needsBypass()) return completeWithSetting(task, reason = null)
        scope.launch {
            val waiting =
                dependencies
                    .observe(task.id)
                    .first()
                    .prerequisites
                    .filter { it.state.isOpen && it.kind != DependencyKind.OPTIONAL }
                    .map { it.title }
            _bypass.value = BypassRequest(task, strict = task.openStrict > 0, waitingFor = waiting)
        }
    }

    fun confirmBypass(reason: String) {
        val request = _bypass.value ?: return
        _bypass.value = null
        val note = reason.trim()
        completeWithSetting(request.task, if (note.isEmpty()) REASON_BYPASS else "$REASON_BYPASS: $note")
    }

    fun dismissBypass() {
        _bypass.value = null
    }

    /** Reads the parent-completion setting: complete subtasks, leave them, or ask with a dialog. */
    private fun completeWithSetting(task: Task, reason: String?) {
        scope.launch {
            when (parentCompletion.current()) {
                ParentCompletion.COMPLETE -> {
                    completeWithChildren(task, reason)
                }

                ParentCompletion.LEAVE -> {
                    completeNow(task, reason)
                }

                ParentCompletion.ASK -> {
                    val hasOpenChildren = repository.observeSubtasks(task.id).first().any { it.state.isOpen }
                    if (hasOpenChildren) {
                        _parentCompletionRequest.value = ParentCompletionRequest(task, reason)
                    } else {
                        completeNow(task, reason)
                    }
                }
            }
        }
    }

    fun confirmParentCompletion(completeChildren: Boolean) {
        val request = _parentCompletionRequest.value ?: return
        _parentCompletionRequest.value = null
        if (completeChildren) {
            completeWithChildren(request.task, request.reason)
        } else {
            completeNow(request.task, request.reason)
        }
    }

    fun dismissParentCompletion() {
        _parentCompletionRequest.value = null
    }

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
                if (move.state in REASON_STATES) {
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
    fun makeIndependent(task: Task) {
        val previous = task.parentId
        scope.launch {
            val outcome = repository.setParent(task.id, null)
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

    /** Moves a task under [newParentId]; undo puts it back under its old parent. */
    fun moveUnder(task: Task, newParentId: String) {
        val previous = task.parentId
        scope.launch {
            val outcome = repository.setParent(task.id, newParentId)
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

    private fun completeNow(task: Task, reason: String?) {
        val previous = task.state
        scope.launch {
            val outcome = repository.setState(task.id, TaskState.COMPLETED, reason)
            if (outcome is Outcome.Success) {
                queue.send(UserMessage(Res.string.tasks_completed, undo = { setState(task.id, previous) }))
            } else {
                queue.reportFailure(outcome)
            }
        }
    }

    /** Completes the task and its open subtasks; undo reopens the parent and the completed children. */
    private fun completeWithChildren(task: Task, reason: String?) {
        val previous = task.state
        scope.launch {
            val children = repository.observeSubtasks(task.id).first().filter { it.state.isOpen }
            val outcome = repository.completeWithChildren(task.id)
            if (outcome is Outcome.Success) {
                queue.send(
                    UserMessage(
                        Res.string.tasks_completed,
                        undo = {
                            scope.launch {
                                queue.reportFailure(repository.setState(task.id, previous))
                                children.forEach { child ->
                                    queue.reportFailure(repository.setState(child.id, child.state))
                                }
                            }
                        },
                    ),
                )
            } else {
                queue.reportFailure(outcome)
            }
        }
    }

    private fun setState(id: String, state: TaskState) {
        scope.launch { queue.reportFailure(repository.setState(id, state)) }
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
