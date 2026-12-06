package it.matteopinna.myroutines.app.windows

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class WindowsSettingsViewModel(
    private val repository: WindowsSettingsRepository,
) : ViewModel() {
    val settings: StateFlow<WindowsSettings?> =
        repository.observe().stateIn(viewModelScope, SharingStarted.Eagerly, null)

    private val rejectedChange = MutableStateFlow<ShortcutChange?>(null)

    /** Why the last recorded chord was refused; cleared by the next attempt. */
    val rejected: StateFlow<ShortcutChange?> = rejectedChange

    fun onShortcutRecorded(action: ShortcutAction, chord: KeyChord) {
        val current = settings.value?.shortcuts ?: return
        viewModelScope.launch {
            val change = repository.setShortcut(current, action, chord)
            rejectedChange.update { change.takeUnless { it is ShortcutChange.Applied } }
        }
    }

    fun onRecordingStarted() = rejectedChange.update { null }

    fun onShortcutsReset() =
        launch {
            rejectedChange.update { null }
            repository.resetShortcuts()
        }

    fun onStartupSelected(mode: StartupMode) = launch { repository.setStartup(mode) }

    fun onCloseBehaviorSelected(behavior: CloseBehavior) = launch { repository.setCloseBehavior(behavior) }

    fun onMiniWindowChanged(enabled: Boolean) = launch { repository.setMiniWindow(enabled) }

    fun onTrayItemChanged(item: TrayMenuItem, shown: Boolean) {
        val current = settings.value?.trayItems ?: return
        launch { repository.setTrayItems(if (shown) current + item else current - item) }
    }

    fun onReset() =
        launch {
            rejectedChange.update { null }
            repository.reset()
        }

    private fun launch(block: suspend () -> Unit) {
        viewModelScope.launch { block() }
    }
}
