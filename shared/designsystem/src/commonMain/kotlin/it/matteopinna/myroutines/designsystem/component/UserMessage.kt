package it.matteopinna.myroutines.designsystem.component

import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.designsystem.resources.Res
import it.matteopinna.myroutines.designsystem.resources.error_save
import it.matteopinna.myroutines.designsystem.resources.undo
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.receiveAsFlow
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.getString

/** Short feedback after an action. With [undo], the snackbar offers "Annulla". */
data class UserMessage(
    val text: StringResource,
    /** Values for the placeholders of [text], for messages like "Attività completate: 5". */
    val args: List<Any> = emptyList(),
    val undo: (() -> Unit)? = null,
)

/** One-shot messages from a ViewModel to its screen. */
class MessageQueue {
    private val channel = Channel<UserMessage>(Channel.BUFFERED)
    val messages: Flow<UserMessage> = channel.receiveAsFlow()

    fun send(message: UserMessage) {
        channel.trySend(message)
    }

    /** Reports a failed write so the user knows the change was not kept. */
    fun reportFailure(outcome: Outcome<*>) {
        if (outcome is Outcome.Failure) send(UserMessage(Res.string.error_save))
    }
}

@Composable
fun ShowMessages(messages: Flow<UserMessage>) {
    val snackbar = LocalSnackbarHostState.current
    LaunchedEffect(messages) {
        messages.collect { message ->
            val result =
                snackbar.showSnackbar(
                    message = getString(message.text, *message.args.toTypedArray()),
                    actionLabel = message.undo?.let { getString(Res.string.undo) },
                    duration = SnackbarDuration.Short,
                )
            if (result == SnackbarResult.ActionPerformed) message.undo?.invoke()
        }
    }
}
