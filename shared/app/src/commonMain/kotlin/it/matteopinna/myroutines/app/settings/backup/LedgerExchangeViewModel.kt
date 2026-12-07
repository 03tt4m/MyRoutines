package it.matteopinna.myroutines.app.settings.backup

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import it.matteopinna.myroutines.app.platform.FileTransfer
import it.matteopinna.myroutines.app.resources.Res
import it.matteopinna.myroutines.app.resources.ledger_exported
import it.matteopinna.myroutines.app.resources.ledger_failed
import it.matteopinna.myroutines.app.resources.ledger_imported
import it.matteopinna.myroutines.app.resources.ledger_unreadable
import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.database.export.ActivityExchange
import it.matteopinna.myroutines.database.export.ExchangeFormat
import it.matteopinna.myroutines.database.export.ImportPreview
import it.matteopinna.myroutines.designsystem.component.MessageQueue
import it.matteopinna.myroutines.designsystem.component.UserMessage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class LedgerExchangeState(
    val busy: Boolean = false,
    /** A read file waiting for the user's confirmation. */
    val preview: ImportPreview? = null,
)

/** Export and import of the Activity Ledger, in the backup settings. */
class LedgerExchangeViewModel(
    private val exchange: ActivityExchange,
) : ViewModel() {
    private var file: ByteArray = ByteArray(0)
    private val queue = MessageQueue()
    val messages = queue.messages

    private val mutableState = MutableStateFlow(LedgerExchangeState())
    val state: StateFlow<LedgerExchangeState> = mutableState.asStateFlow()

    fun export(format: ExchangeFormat, transfer: FileTransfer) =
        work {
            val file = exchange.export(format)
            if (transfer.save(file.name, file.mimeType, file.bytes)) queue.send(UserMessage(Res.string.ledger_exported))
        }

    fun chooseFile(transfer: FileTransfer) =
        work {
            val bytes = transfer.open() ?: return@work
            file = bytes
            val preview = exchange.preview(bytes)
            if (preview == null) queue.send(UserMessage(Res.string.ledger_unreadable))
            mutableState.update { it.copy(preview = preview) }
        }

    /** Reads the same file again taking [field] from [column]. */
    fun map(field: String, column: String) =
        work {
            val chosen =
                mutableState.value.preview
                    ?.mapping
                    .orEmpty() + (field to column)
            mutableState.update { it.copy(preview = exchange.preview(file, chosen)) }
        }

    fun cancel() = mutableState.update { it.copy(preview = null) }

    fun apply() {
        val preview = mutableState.value.preview ?: return
        cancel()
        work {
            when (val result = exchange.apply(preview)) {
                is Outcome.Success -> {
                    val ids = result.value
                    queue.send(UserMessage(Res.string.ledger_imported, listOf(ids.size), undo = { undo(ids) }))
                }

                is Outcome.Failure -> {
                    queue.send(UserMessage(Res.string.ledger_failed))
                }
            }
        }
    }

    private fun undo(ids: List<String>) {
        viewModelScope.launch {
            if (exchange.undo(ids) is Outcome.Failure) queue.send(UserMessage(Res.string.ledger_failed))
        }
    }

    private fun work(block: suspend () -> Unit) {
        if (mutableState.value.busy) return
        mutableState.update { it.copy(busy = true) }
        viewModelScope.launch {
            try {
                block()
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                queue.send(UserMessage(Res.string.ledger_failed))
            } finally {
                mutableState.update { it.copy(busy = false) }
            }
        }
    }
}
