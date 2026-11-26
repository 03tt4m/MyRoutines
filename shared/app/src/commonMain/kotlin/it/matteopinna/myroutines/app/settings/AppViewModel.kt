package it.matteopinna.myroutines.app.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import it.matteopinna.myroutines.designsystem.theme.ThemeMode
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class AppViewModel(
    private val appearanceRepository: AppearanceSettingsRepository,
) : ViewModel() {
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
