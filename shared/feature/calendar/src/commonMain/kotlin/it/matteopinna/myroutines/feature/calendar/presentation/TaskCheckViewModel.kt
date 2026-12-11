package it.matteopinna.myroutines.feature.calendar.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.core.task.TaskCheck
import it.matteopinna.myroutines.designsystem.component.MessageQueue
import it.matteopinna.myroutines.designsystem.component.UserMessage
import it.matteopinna.myroutines.feature.calendar.resources.Res
import it.matteopinna.myroutines.feature.calendar.resources.task_checked
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private const val STOP_TIMEOUT_MS = 5_000L

/** Ticking tasks off from the Planner and the Calendar, with undo. */
internal class TaskCheckViewModel(
    private val check: TaskCheck,
) : ViewModel() {
    private val queue = MessageQueue()
    val messages = queue.messages
    val done = check.observeDone().stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptySet())

    fun toggle(taskId: String, checked: Boolean, onNeedsPage: (String) -> Unit) {
        viewModelScope.launch {
            if (!checked) {
                queue.reportFailure(check.reopen(taskId))
                return@launch
            }
            when (val outcome = check.complete(taskId)) {
                is Outcome.Failure -> queue.reportFailure(outcome)
                is Outcome.Success -> if (outcome.value) completed(taskId) else onNeedsPage(taskId)
            }
        }
    }

    private fun completed(taskId: String) {
        queue.send(
            UserMessage(Res.string.task_checked, undo = {
                viewModelScope.launch { queue.reportFailure(check.reopen(taskId)) }
            }),
        )
    }
}
