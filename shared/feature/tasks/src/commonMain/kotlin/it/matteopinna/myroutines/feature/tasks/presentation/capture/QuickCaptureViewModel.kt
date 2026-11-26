package it.matteopinna.myroutines.feature.tasks.presentation.capture

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.feature.tasks.domain.InboxRepository
import it.matteopinna.myroutines.feature.tasks.presentation.common.MessageQueue
import it.matteopinna.myroutines.feature.tasks.presentation.common.UserMessage
import it.matteopinna.myroutines.feature.tasks.resources.Res
import it.matteopinna.myroutines.feature.tasks.resources.capture_saved
import kotlinx.coroutines.launch

class QuickCaptureViewModel(
    private val inbox: InboxRepository,
) : ViewModel() {
    private val queue = MessageQueue()
    val messages = queue.messages

    fun capture(text: String) {
        if (text.isBlank()) return
        viewModelScope.launch {
            when (val outcome = inbox.capture(text)) {
                is Outcome.Success -> {
                    queue.send(
                        UserMessage(Res.string.capture_saved, undo = { undo(outcome.value.id) }),
                    )
                }

                is Outcome.Failure -> {
                    queue.reportFailure(outcome)
                }
            }
        }
    }

    private fun undo(id: String) {
        viewModelScope.launch { queue.reportFailure(inbox.delete(id)) }
    }
}
