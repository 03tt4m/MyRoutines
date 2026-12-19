package it.matteopinna.myroutines.app.settings.backup

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import it.matteopinna.myroutines.app.platform.FileTransfer
import it.matteopinna.myroutines.app.resources.Res
import it.matteopinna.myroutines.app.resources.backup_done
import it.matteopinna.myroutines.app.resources.backup_failed
import it.matteopinna.myroutines.app.resources.backup_recovered
import it.matteopinna.myroutines.app.resources.backup_restored
import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.database.backup.BackupInspection
import it.matteopinna.myroutines.database.backup.BackupPreview
import it.matteopinna.myroutines.database.backup.BackupReason
import it.matteopinna.myroutines.database.backup.BackupService
import it.matteopinna.myroutines.database.backup.RejectReason
import it.matteopinna.myroutines.database.backup.RestoreArea
import it.matteopinna.myroutines.database.backup.SelectiveRestore
import it.matteopinna.myroutines.database.backup.StoredBackup
import it.matteopinna.myroutines.database.export.CsvExporter
import it.matteopinna.myroutines.database.export.ExportFile
import it.matteopinna.myroutines.database.export.ExportFormat
import it.matteopinna.myroutines.database.export.ExportableTable
import it.matteopinna.myroutines.designsystem.component.MessageQueue
import it.matteopinna.myroutines.designsystem.component.UserMessage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class BackupUiState(
    val stored: List<StoredBackup> = emptyList(),
    val tables: List<ExportableTable> = emptyList(),
    val selectedTables: Set<String> = emptySet(),
    val busy: Boolean = false,
    /** A checked backup waiting for the user's confirmation. */
    val preview: BackupPreview? = null,
    val rejection: RejectReason? = null,
)

class BackupViewModel(
    private val backups: BackupService,
    private val csv: CsvExporter,
    private val selective: SelectiveRestore,
) : ViewModel() {
    private val queue = MessageQueue()
    val messages = queue.messages

    private val mutableState = MutableStateFlow(BackupUiState())
    val state: StateFlow<BackupUiState> = mutableState

    init {
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            val stored = backups.storedBackups()
            val tables = csv.available()
            mutableState.update { it.copy(stored = stored, tables = tables) }
        }
    }

    fun saveBackup(transfer: FileTransfer) =
        work {
            when (val result = backups.exportJson()) {
                is Outcome.Success -> {
                    val name = "myroutines-backup.json"
                    if (transfer.save(
                            name,
                            "application/json",
                            result.value,
                        )
                    ) {
                        queue.send(UserMessage(Res.string.backup_done))
                    }
                }

                is Outcome.Failure -> {
                    queue.send(UserMessage(Res.string.backup_failed))
                }
            }
        }

    fun saveInApp() =
        work {
            when (backups.saveToStore(BackupReason.MANUAL)) {
                is Outcome.Success -> queue.send(UserMessage(Res.string.backup_done))
                is Outcome.Failure -> queue.send(UserMessage(Res.string.backup_failed))
            }
            refresh()
        }

    fun chooseFile(transfer: FileTransfer) = work { transfer.open()?.let { inspect(it) } }

    fun chooseStored(name: String) =
        work {
            when (val bytes = backups.readStored(name)) {
                is Outcome.Success -> inspect(bytes.value)
                is Outcome.Failure -> queue.send(UserMessage(Res.string.backup_failed))
            }
        }

    fun confirmRestore() {
        val preview = state.value.preview ?: return
        mutableState.update { it.copy(preview = null) }
        work {
            when (backups.restore(preview)) {
                is Outcome.Success -> queue.send(UserMessage(Res.string.backup_restored))
                is Outcome.Failure -> queue.send(UserMessage(Res.string.backup_failed))
            }
            refresh()
        }
    }

    fun dismiss() = mutableState.update { it.copy(preview = null, rejection = null) }

    fun toggleTable(name: String) =
        mutableState.update {
            it.copy(
                selectedTables =
                    if (name in
                        it.selectedTables
                    ) {
                        it.selectedTables - name
                    } else {
                        it.selectedTables + name
                    },
            )
        }

    fun toggleAllTables() =
        mutableState.update {
            val all = it.tables.map(ExportableTable::name).toSet()
            it.copy(selectedTables = if (it.selectedTables == all) emptySet() else all)
        }

    fun export(transfer: FileTransfer, format: ExportFormat) =
        work {
            when (val result = csv.export(state.value.selectedTables, format, TableLabels::of)) {
                is Outcome.Success -> {
                    val file: ExportFile = result.value
                    if (transfer.save(file.name, file.mimeType, file.bytes)) {
                        queue.send(UserMessage(Res.string.backup_done))
                    }
                }

                is Outcome.Failure -> {
                    queue.send(UserMessage(Res.string.backup_failed))
                }
            }
        }

    /** Brings back only [areas] of the previewed backup, without removing anything. */
    fun confirmSelective(areas: Set<RestoreArea>) {
        val preview = state.value.preview ?: return
        mutableState.update { it.copy(preview = null) }
        work {
            when (val result = selective.restore(preview, areas)) {
                is Outcome.Success -> queue.send(UserMessage(Res.string.backup_recovered, listOf(result.value)))
                is Outcome.Failure -> queue.send(UserMessage(Res.string.backup_failed))
            }
            refresh()
        }
    }

    /** A backup downloaded from elsewhere (Google Drive): same checks and confirmation as a file. */
    fun restoreFrom(bytes: ByteArray) = work { inspect(bytes) }

    private suspend fun inspect(bytes: ByteArray) {
        when (val inspection = backups.inspect(bytes)) {
            is BackupInspection.Ready -> mutableState.update { it.copy(preview = inspection.preview) }
            is BackupInspection.Rejected -> mutableState.update { it.copy(rejection = inspection.reason) }
        }
    }

    private fun work(block: suspend () -> Unit) {
        if (state.value.busy) return
        mutableState.update { it.copy(busy = true) }
        viewModelScope.launch {
            try {
                block()
            } catch (error: CancellationException) {
                throw error
            } catch (
                @Suppress("TooGenericExceptionCaught", "SwallowedException") error: Exception,
            ) {
                // A failure nobody expected shows as a message instead of closing the app (E-A4-1).
                queue.send(UserMessage(Res.string.backup_failed))
            } finally {
                mutableState.update { it.copy(busy = false) }
            }
        }
    }
}
