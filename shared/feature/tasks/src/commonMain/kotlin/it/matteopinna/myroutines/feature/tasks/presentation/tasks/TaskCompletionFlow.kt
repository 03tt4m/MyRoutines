package it.matteopinna.myroutines.feature.tasks.presentation.tasks

import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.designsystem.component.MessageQueue
import it.matteopinna.myroutines.designsystem.component.UserMessage
import it.matteopinna.myroutines.feature.tasks.data.ParentCompletionSettings
import it.matteopinna.myroutines.feature.tasks.domain.DependencyKind
import it.matteopinna.myroutines.feature.tasks.domain.DependencyRepository
import it.matteopinna.myroutines.feature.tasks.domain.ParentCompletion
import it.matteopinna.myroutines.feature.tasks.domain.Task
import it.matteopinna.myroutines.feature.tasks.domain.TaskRepository
import it.matteopinna.myroutines.feature.tasks.domain.TaskState
import it.matteopinna.myroutines.feature.tasks.domain.needsBypass
import it.matteopinna.myroutines.feature.tasks.resources.Res
import it.matteopinna.myroutines.feature.tasks.resources.tasks_completed
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/** Completing a task: the questions about open prerequisites and subtasks, and the undo. */
internal class TaskCompletionFlow(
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

    /** Completes the task, asking first when it waits for prerequisites or does not meet its own criteria. */
    fun complete(task: Task) {
        scope.launch {
            val unmet = repository.unmetCriteria(task.id)
            if (!task.needsBypass() && unmet.isEmpty()) {
                completeWithSetting(task, reason = null)
                return@launch
            }
            val waiting =
                if (task.needsBypass()) {
                    dependencies
                        .observe(task.id)
                        .first()
                        .prerequisites
                        .filter { it.state.isOpen && it.kind != DependencyKind.OPTIONAL }
                        .map { it.title }
                } else {
                    emptyList()
                }
            _bypass.value = BypassRequest(task, strict = task.openStrict > 0, waiting, unmet)
        }
    }

    fun confirmBypass(reason: String) {
        val request = _bypass.value ?: return
        _bypass.value = null
        val note = reason.trim()
        completeWithSetting(
            request.task,
            if (note.isEmpty()) TaskActions.REASON_BYPASS else "$TaskActions.REASON_BYPASS: $note",
        )
    }

    fun dismissBypass() {
        _bypass.value = null
    }

    /** Reads the parent-completion setting: complete subtasks, leave them, or ask with a dialog. */
    private fun completeWithSetting(task: Task, reason: String?) {
        scope.launch {
            when (parentCompletion.current(task.projectId, task.categoryId)) {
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

    fun setState(id: String, state: TaskState) {
        scope.launch { queue.reportFailure(repository.setState(id, state)) }
    }
}
