package it.matteopinna.myroutines.designsystem.component

import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import it.matteopinna.myroutines.core.error.AppError
import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.designsystem.resources.Res
import it.matteopinna.myroutines.designsystem.resources.error_conflict
import it.matteopinna.myroutines.designsystem.resources.error_cycle
import it.matteopinna.myroutines.designsystem.resources.error_duplicate_name
import it.matteopinna.myroutines.designsystem.resources.error_end_before_start
import it.matteopinna.myroutines.designsystem.resources.error_invalid
import it.matteopinna.myroutines.designsystem.resources.error_missing_text
import it.matteopinna.myroutines.designsystem.resources.error_not_found
import it.matteopinna.myroutines.designsystem.resources.error_out_of_range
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
    /** A question the message asks: the snackbar offers [MessageAction.label], used when there is no [undo]. */
    val action: MessageAction? = null,
    val undo: (() -> Unit)? = null,
)

/** The answer a message offers to its question. */
data class MessageAction(
    val label: StringResource,
    val run: () -> Unit,
)

/** The sentence for a failed change: the reason in plain Italian, never the developer message. */
fun failureText(error: AppError): StringResource =
    when (error) {
        is AppError.Validation -> {
            when (error.reason) {
                AppError.Validation.Reason.MISSING_TEXT -> Res.string.error_missing_text
                AppError.Validation.Reason.END_BEFORE_START -> Res.string.error_end_before_start
                AppError.Validation.Reason.OUT_OF_RANGE -> Res.string.error_out_of_range
                AppError.Validation.Reason.CYCLE -> Res.string.error_cycle
                AppError.Validation.Reason.DUPLICATE_NAME -> Res.string.error_duplicate_name
                AppError.Validation.Reason.NOT_FOUND -> Res.string.error_not_found
                AppError.Validation.Reason.INVALID -> Res.string.error_invalid
            }
        }

        is AppError.NotFound -> {
            Res.string.error_not_found
        }

        is AppError.Conflict -> {
            Res.string.error_conflict
        }

        is AppError.Storage -> {
            Res.string.error_save
        }
    }

/** One-shot messages from a ViewModel to its screen. */
class MessageQueue {
    private val channel = Channel<UserMessage>(Channel.BUFFERED)
    val messages: Flow<UserMessage> = channel.receiveAsFlow()

    fun send(message: UserMessage) {
        channel.trySend(message)
    }

    /** Reports a failed write so the user knows the change was not kept, and why when the domain says so. */
    fun reportFailure(outcome: Outcome<*>) {
        if (outcome is Outcome.Failure) send(UserMessage(failureText(outcome.error)))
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
                    actionLabel =
                        message.undo?.let { getString(Res.string.undo) } ?: message.action?.let { getString(it.label) },
                    duration =
                        if (message.undo != null || message.action != null) {
                            SnackbarDuration.Long
                        } else {
                            SnackbarDuration.Short
                        },
                )
            if (result == SnackbarResult.ActionPerformed) (message.undo ?: message.action?.run)?.invoke()
        }
    }
}
