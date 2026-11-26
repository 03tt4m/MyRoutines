package it.matteopinna.myroutines.feature.tasks.presentation.tasks

import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.feature.tasks.domain.Task
import it.matteopinna.myroutines.feature.tasks.domain.TaskRepository
import it.matteopinna.myroutines.feature.tasks.domain.TaskState
import it.matteopinna.myroutines.feature.tasks.presentation.common.MessageQueue
import it.matteopinna.myroutines.feature.tasks.presentation.common.UserMessage
import it.matteopinna.myroutines.feature.tasks.resources.Res
import it.matteopinna.myroutines.feature.tasks.resources.tasks_completed
import it.matteopinna.myroutines.feature.tasks.resources.tasks_deleted
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/** Completion and deletion with undo, shared by Tasks and Today. */
internal class TaskActions(
    private val repository: TaskRepository,
    private val queue: MessageQueue,
    private val scope: CoroutineScope,
) {
    fun toggleCompleted(task: Task) {
        val previous = task.state
        val next = if (task.isCompleted) TaskState.TODO else TaskState.COMPLETED
        scope.launch {
            val outcome = repository.setState(task.id, next)
            if (outcome is Outcome.Success && next == TaskState.COMPLETED) {
                queue.send(UserMessage(Res.string.tasks_completed, undo = { setState(task.id, previous) }))
            } else {
                queue.reportFailure(outcome)
            }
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

    private fun setState(id: String, state: TaskState) {
        scope.launch { queue.reportFailure(repository.setState(id, state)) }
    }

    private fun restore(id: String) {
        scope.launch { queue.reportFailure(repository.restore(id)) }
    }
}
