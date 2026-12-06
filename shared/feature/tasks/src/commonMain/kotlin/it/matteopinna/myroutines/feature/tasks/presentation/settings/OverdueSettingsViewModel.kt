package it.matteopinna.myroutines.feature.tasks.presentation.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import it.matteopinna.myroutines.feature.tasks.data.OverdueSettings
import it.matteopinna.myroutines.feature.tasks.domain.OverduePolicy
import it.matteopinna.myroutines.feature.tasks.presentation.inbox.STOP_TIMEOUT_MS
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class OverdueSettingsViewModel(
    private val settings: OverdueSettings,
) : ViewModel() {
    val policy: StateFlow<OverduePolicy> =
        settings.observe().stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            OverduePolicy.DEFAULT,
        )

    fun select(policy: OverduePolicy) {
        viewModelScope.launch { settings.set(policy) }
    }
}
