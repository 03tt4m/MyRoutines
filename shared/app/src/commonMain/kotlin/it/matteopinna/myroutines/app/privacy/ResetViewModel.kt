package it.matteopinna.myroutines.app.privacy

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import it.matteopinna.myroutines.sync.engine.SyncCoordinator
import it.matteopinna.myroutines.sync.engine.SyncStatus
import it.matteopinna.myroutines.sync.reset.DataReset
import it.matteopinna.myroutines.sync.reset.ResetResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

data class ResetState(
    val running: Boolean = false,
    val result: ResetResult? = null,
)

class ResetViewModel(
    private val reset: DataReset,
    sync: SyncCoordinator,
) : ViewModel() {
    val sync: StateFlow<SyncStatus> = sync.status

    private val mutableState = MutableStateFlow(ResetState())
    val state: StateFlow<ResetState> = mutableState

    /** A second tap while it runs does nothing. */
    fun run(cloud: Boolean, device: Boolean) {
        if (state.value.running || (!cloud && !device)) return
        mutableState.value = ResetState(running = true)
        viewModelScope.launch {
            mutableState.value = ResetState(result = reset.run(cloud, device))
        }
    }
}
