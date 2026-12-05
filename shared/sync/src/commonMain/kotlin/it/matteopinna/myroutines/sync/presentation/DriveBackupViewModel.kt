package it.matteopinna.myroutines.sync.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import it.matteopinna.myroutines.designsystem.component.MessageQueue
import it.matteopinna.myroutines.designsystem.component.UserMessage
import it.matteopinna.myroutines.sync.auth.SignInCancelled
import it.matteopinna.myroutines.sync.drive.DriveBackupState
import it.matteopinna.myroutines.sync.drive.DriveBackups
import it.matteopinna.myroutines.sync.drive.DriveConsent
import it.matteopinna.myroutines.sync.drive.DriveFile
import it.matteopinna.myroutines.sync.resources.Res
import it.matteopinna.myroutines.sync.resources.drive_connect_failed
import it.matteopinna.myroutines.sync.resources.drive_error_api_disabled
import it.matteopinna.myroutines.sync.resources.drive_error_scopes
import it.matteopinna.myroutines.sync.resources.drive_list_failed
import it.matteopinna.myroutines.sync.resources.drive_upload_failed
import it.matteopinna.myroutines.sync.resources.drive_uploaded
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.StringResource

/** Settings > Backup > Google Drive (ADR 0015). */
class DriveBackupViewModel(
    private val drive: DriveBackups,
) : ViewModel() {
    val messages = MessageQueue()
    val available: Boolean get() = drive.available

    val state: StateFlow<DriveBackupState?> =
        drive.observe().stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_MS), null)

    private val _busy = MutableStateFlow(false)
    val busy: StateFlow<Boolean> = _busy.asStateFlow()

    /** Null until the user asks to see them. */
    private val _files = MutableStateFlow<List<DriveFile>?>(null)
    val files: StateFlow<List<DriveFile>?> = _files.asStateFlow()

    fun connect(consent: DriveConsent) =
        work(Res.string.drive_connect_failed) {
            consent.grant()
            drive.markConnected()
        }

    fun disconnect() =
        work(Res.string.drive_connect_failed) {
            drive.disconnect()
            _files.value = null
        }

    fun setAutomatic(enabled: Boolean) {
        viewModelScope.launch { drive.setAutomatic(enabled) }
    }

    fun uploadNow() =
        work(Res.string.drive_upload_failed) {
            drive.upload()
            messages.send(UserMessage(Res.string.drive_uploaded))
            if (_files.value != null) _files.value = drive.list()
        }

    fun showFiles() = work(Res.string.drive_list_failed) { _files.value = drive.list() }

    /** Downloads [file] and hands its bytes to the usual restore checks and confirmation. */
    fun restore(file: DriveFile, onBytes: (ByteArray) -> Unit) =
        work(Res.string.drive_list_failed) { onBytes(drive.download(file)) }

    fun isThisDevice(file: DriveFile): Boolean = drive.isThisDevice(file)

    private fun work(failure: StringResource, block: suspend () -> Unit) {
        if (_busy.value) return
        _busy.value = true
        viewModelScope.launch {
            try {
                block()
            } catch (cancel: CancellationException) {
                throw cancel
            } catch (_: SignInCancelled) {
                // Closed the consent screen: nothing to say.
            } catch (
                @Suppress("TooGenericExceptionCaught") error: Exception,
            ) {
                messages.send(
                    googleFailure(error, failure, Res.string.drive_error_scopes, Res.string.drive_error_api_disabled),
                )
            } finally {
                _busy.value = false
            }
        }
    }

    private companion object {
        const val STOP_MS = 5_000L
    }
}
