package it.matteopinna.myroutines.feature.tasks.presentation.editor

import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.designsystem.component.MessageQueue
import it.matteopinna.myroutines.designsystem.component.UserMessage
import it.matteopinna.myroutines.feature.tasks.domain.RecurrenceRepository
import it.matteopinna.myroutines.feature.tasks.domain.RecurrenceRule
import it.matteopinna.myroutines.feature.tasks.resources.Res
import it.matteopinna.myroutines.feature.tasks.resources.repeat_error
import it.matteopinna.myroutines.feature.tasks.resources.repeat_skipped
import it.matteopinna.myroutines.feature.tasks.resources.repeat_stopped
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/** The repeat rule of one task. */
internal class TaskRecurrenceActions(
    private val taskId: String,
    private val recurrence: RecurrenceRepository,
    private val queue: MessageQueue,
    private val scope: CoroutineScope,
) {
    fun setRule(rule: RecurrenceRule, onSaved: () -> Unit) {
        scope.launch {
            when (val outcome = recurrence.setRule(taskId, rule)) {
                is Outcome.Success -> onSaved()
                is Outcome.Failure -> queue.send(UserMessage(Res.string.repeat_error))
            }
        }
    }

    fun stopRepeating() {
        scope.launch {
            val outcome = recurrence.stop(taskId)
            if (outcome is Outcome.Success) {
                queue.send(
                    UserMessage(Res.string.repeat_stopped),
                )
            } else {
                queue.reportFailure(outcome)
            }
        }
    }

    fun skipOccurrence() {
        scope.launch {
            val outcome = recurrence.skip(taskId)
            if (outcome is Outcome.Success) {
                queue.send(
                    UserMessage(Res.string.repeat_skipped),
                )
            } else {
                queue.reportFailure(outcome)
            }
        }
    }
}
