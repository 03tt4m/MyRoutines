package it.matteopinna.myroutines.app.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import it.matteopinna.myroutines.database.backup.AutomaticBackups
import it.matteopinna.myroutines.designsystem.theme.ThemeMode
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class AppViewModel(
    private val appearanceRepository: AppearanceSettingsRepository,
    private val automaticBackups: AutomaticBackups,
) : ViewModel() {
    init {
        // Daily copy of the data, taken in the background at app start.
        viewModelScope.launch { automaticBackups.runIfDue() }
    }

    val appearance: StateFlow<AppearanceSettings> =
        appearanceRepository
            .observe()
            .stateIn(viewModelScope, SharingStarted.Eagerly, AppearanceSettings())

    fun onThemeModeSelected(mode: ThemeMode) {
        viewModelScope.launch { appearanceRepository.setThemeMode(mode) }
    }

    fun onAmoledChanged(enabled: Boolean) {
        viewModelScope.launch { appearanceRepository.setAmoled(enabled) }
    }
}
