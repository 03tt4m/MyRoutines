package it.matteopinna.myroutines.feature.calendar.presentation.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import it.matteopinna.myroutines.feature.calendar.data.ConflictConfirmationSettings
import it.matteopinna.myroutines.feature.calendar.domain.ConflictConfirmationPolicy
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class ConflictConfirmationSettingsViewModel(
    private val settings: ConflictConfirmationSettings,
) : ViewModel() {
    val policy: StateFlow<ConflictConfirmationPolicy> =
        settings.observe().stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            ConflictConfirmationPolicy.DEFAULT,
        )

    fun select(policy: ConflictConfirmationPolicy) {
        viewModelScope.launch { settings.set(policy) }
    }

    private companion object {
        const val STOP_TIMEOUT_MS = 5_000L
    }
}
