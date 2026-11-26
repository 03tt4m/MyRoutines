package it.matteopinna.myroutines.feature.tasks.presentation.tasks

import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.designsystem.component.MessageQueue
import it.matteopinna.myroutines.designsystem.component.UserMessage
import it.matteopinna.myroutines.feature.tasks.domain.BatchAction
import it.matteopinna.myroutines.feature.tasks.domain.BatchPreview
import it.matteopinna.myroutines.feature.tasks.domain.Task
import it.matteopinna.myroutines.feature.tasks.domain.TaskRepository
import it.matteopinna.myroutines.feature.tasks.domain.TaskState
import it.matteopinna.myroutines.feature.tasks.domain.applyTo
import it.matteopinna.myroutines.feature.tasks.domain.details
import it.matteopinna.myroutines.feature.tasks.resources.Res
import it.matteopinna.myroutines.feature.tasks.resources.batch_completed
import it.matteopinna.myroutines.feature.tasks.resources.batch_deleted
import it.matteopinna.myroutines.feature.tasks.resources.batch_reopened
import it.matteopinna.myroutines.feature.tasks.resources.batch_updated
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/**
 * Applies a confirmed [BatchPreview] task by task (each write is its own local transaction, so a failure
 * leaves the rest done) and offers one "Annulla" that puts every changed task back as it was.
 */
internal class TaskBatchRunner(
    private val repository: TaskRepository,
    private val queue: MessageQueue,
    private val scope: CoroutineScope,
) {
    fun run(preview: BatchPreview) {
        if (preview.isNoOp) return
        scope.launch {
            val done = mutableListOf<Task>()
            var failure: Outcome.Failure? = null
            preview.affected.forEach { task ->
                when (val outcome = apply(preview.action, task)) {
                    is Outcome.Success -> done += task
                    is Outcome.Failure -> failure = failure ?: outcome
                }
            }
            failure?.let(queue::reportFailure)
            if (done.isNotEmpty()) {
                queue.send(
                    UserMessage(
                        text = preview.action.message(),
                        undo = { revert(preview.action, done) },
                        args = listOf(done.size),
                    ),
                )
            }
        }
    }

    private suspend fun apply(action: BatchAction, task: Task): Outcome<Unit> =
        when (action) {
            BatchAction.Complete -> repository.setState(task.id, TaskState.COMPLETED)
            BatchAction.Reopen -> repository.setState(task.id, TaskState.TODO)
            BatchAction.Delete -> repository.delete(task.id)
            else -> repository.updateDetails(task.id, requireNotNull(action.applyTo(task)))
        }

    private fun revert(action: BatchAction, tasks: List<Task>) {
        scope.launch {
            tasks.forEach { task ->
                val outcome =
                    when (action) {
                        BatchAction.Complete, BatchAction.Reopen -> repository.setState(task.id, task.state)
                        BatchAction.Delete -> repository.restore(task.id)
                        else -> repository.updateDetails(task.id, task.details())
                    }
                if (outcome is Outcome.Failure) queue.reportFailure(outcome)
            }
        }
    }

    private fun BatchAction.message() =
        when (this) {
            BatchAction.Complete -> Res.string.batch_completed
            BatchAction.Reopen -> Res.string.batch_reopened
            BatchAction.Delete -> Res.string.batch_deleted
            else -> Res.string.batch_updated
        }
}
