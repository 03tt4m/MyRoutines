package it.matteopinna.myroutines.feature.tasks.presentation.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import it.matteopinna.myroutines.feature.tasks.data.ParentCompletionSettings
import it.matteopinna.myroutines.feature.tasks.domain.ParentCompletion
import it.matteopinna.myroutines.feature.tasks.presentation.inbox.STOP_TIMEOUT_MS
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class ParentCompletionSettingsViewModel(
    private val settings: ParentCompletionSettings,
) : ViewModel() {
    val value: StateFlow<ParentCompletion> =
        settings.observe().stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            ParentCompletion.DEFAULT,
        )

    fun select(value: ParentCompletion) {
        viewModelScope.launch { settings.set(value) }
    }
}
