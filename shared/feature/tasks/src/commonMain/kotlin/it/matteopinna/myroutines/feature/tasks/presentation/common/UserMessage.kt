package it.matteopinna.myroutines.feature.tasks.presentation.common

import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.designsystem.component.LocalSnackbarHostState
import it.matteopinna.myroutines.feature.tasks.resources.Res
import it.matteopinna.myroutines.feature.tasks.resources.error_save
import it.matteopinna.myroutines.feature.tasks.resources.undo
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.receiveAsFlow
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.getString

/** Short feedback after an action. With [undo], the snackbar offers "Annulla". */
data class UserMessage(
    val text: StringResource,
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
                    message = getString(message.text),
                    actionLabel = message.undo?.let { getString(Res.string.undo) },
                    duration = SnackbarDuration.Short,
                )
            if (result == SnackbarResult.ActionPerformed) message.undo?.invoke()
        }
    }
}
