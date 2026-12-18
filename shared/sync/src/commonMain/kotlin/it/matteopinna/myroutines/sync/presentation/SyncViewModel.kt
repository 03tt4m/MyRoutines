package it.matteopinna.myroutines.sync.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import it.matteopinna.myroutines.core.coroutines.AppDispatchers
import it.matteopinna.myroutines.core.storage.KeyValueStore
import it.matteopinna.myroutines.database.sync.SyncConflict
import it.matteopinna.myroutines.database.sync.SyncRows
import it.matteopinna.myroutines.designsystem.component.MessageQueue
import it.matteopinna.myroutines.designsystem.component.UserMessage
import it.matteopinna.myroutines.sync.auth.GoogleSignIn
import it.matteopinna.myroutines.sync.auth.SignInCancelled
import it.matteopinna.myroutines.sync.engine.SyncCoordinator
import it.matteopinna.myroutines.sync.engine.SyncStatus
import it.matteopinna.myroutines.sync.remote.CloudDevice
import it.matteopinna.myroutines.sync.resources.Res
import it.matteopinna.myroutines.sync.resources.sync_device_removed
import it.matteopinna.myroutines.sync.resources.sync_device_revoke_failed
import it.matteopinna.myroutines.sync.resources.sync_device_revoked
import it.matteopinna.myroutines.sync.resources.sync_restored
import it.matteopinna.myroutines.sync.resources.sync_sign_in_failed
import it.matteopinna.myroutines.sync.resources.sync_signed_out_device_not_removed
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

sealed interface DevicesState {
    data object Hidden : DevicesState

    data object Loading : DevicesState

    data class Loaded(
        val devices: List<CloudDevice>,
    ) : DevicesState

    data object Failed : DevicesState
}

class SyncViewModel(
    private val coordinator: SyncCoordinator,
    private val rows: SyncRows,
    private val dispatchers: AppDispatchers,
    private val settings: KeyValueStore,
) : ViewModel() {
    val status: StateFlow<SyncStatus> = coordinator.status
    val pending: StateFlow<Long> =
        rows.observeUnsentCount().stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(STOP_MS),
            0,
        )
    val rejected: StateFlow<Long> =
        rows.observeRejectedCount().stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_MS), 0)
    val conflicts: StateFlow<List<SyncConflict>> =
        rows.observeConflicts().stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_MS), emptyList())
    val messages = MessageQueue()

    /** "Sincronizza in background solo con Wi-Fi": device-local, only the Android background jobs obey it. */
    val wifiOnly: StateFlow<Boolean> =
        settings
            .observe(SyncKeys.WIFI_ONLY)
            .map { it == "true" }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_MS), false)

    private val _signingIn = MutableStateFlow(false)
    val signingIn: StateFlow<Boolean> = _signingIn.asStateFlow()

    /** True subito dopo un accesso riuscito, per proporre il collegamento del calendario. Si azzera quando l'utente risponde. */
    private val _justSignedIn = MutableStateFlow(false)
    val justSignedIn: StateFlow<Boolean> = _justSignedIn.asStateFlow()

    private val _devices = MutableStateFlow<DevicesState>(DevicesState.Hidden)
    val devices: StateFlow<DevicesState> = _devices.asStateFlow()

    private val _removingDeviceId = MutableStateFlow<String?>(null)
    val removingDeviceId: StateFlow<String?> = _removingDeviceId.asStateFlow()

    val deviceId: String get() = rows.deviceId()

    fun signIn(google: GoogleSignIn) {
        if (_signingIn.value) return
        _signingIn.value = true
        viewModelScope.launch {
            try {
                coordinator.signIn(google)
                // Accesso riuscito: proponi il collegamento del calendario.
                _justSignedIn.value = true
            } catch (error: CancellationException) {
                throw error
            } catch (_: SignInCancelled) {
                // The user closed the account picker: nothing to say.
            } catch (
                @Suppress("TooGenericExceptionCaught") error: Exception,
            ) {
                messages.send(googleFailure(error, Res.string.sync_sign_in_failed))
            } finally {
                _signingIn.value = false
            }
        }
    }

    /** L'utente ha risposto alla proposta di collegare il calendario: non riproporla più. */
    fun calendarLinkHandled() {
        _justSignedIn.value = false
    }

    fun syncNow() = coordinator.request(manual = true)

    /** Turns the "Wi-Fi only" background preference on or off; the schedulers pick it up and reschedule. */
    fun setWifiOnly(enabled: Boolean) {
        viewModelScope.launch { settings.put(SyncKeys.WIFI_ONLY, enabled.toString()) }
    }

    fun signOut() {
        viewModelScope.launch {
            val removed = withContext(dispatchers.io) { coordinator.signOut() }
            _devices.value = DevicesState.Hidden
            if (!removed) messages.send(UserMessage(Res.string.sync_signed_out_device_not_removed))
        }
    }

    fun loadDevices() {
        _devices.value = DevicesState.Loading
        viewModelScope.launch {
            _devices.value =
                try {
                    DevicesState.Loaded(coordinator.devices().sortedByDescending { it.lastSyncAt ?: 0 })
                } catch (error: CancellationException) {
                    throw error
                } catch (_: Exception) {
                    DevicesState.Failed
                }
        }
    }

    fun revokeDevice(device: CloudDevice) {
        if (_removingDeviceId.value != null || device.id == deviceId) return
        _removingDeviceId.value = device.id
        viewModelScope.launch {
            try {
                val blocked = withContext(dispatchers.io) { coordinator.revokeDevice(device) }
                messages.send(
                    UserMessage(if (blocked) Res.string.sync_device_revoked else Res.string.sync_device_removed),
                )
                loadDevices()
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                messages.send(UserMessage(Res.string.sync_device_revoke_failed))
            } finally {
                _removingDeviceId.value = null
            }
        }
    }

    fun restore(conflict: SyncConflict) {
        viewModelScope.launch {
            withContext(dispatchers.io) { rows.restore(conflict.id) }
            messages.send(UserMessage(Res.string.sync_restored))
        }
    }

    fun dismiss(conflict: SyncConflict) {
        viewModelScope.launch { withContext(dispatchers.io) { rows.dismiss(conflict.id) } }
    }

    fun dismissAll() {
        viewModelScope.launch { withContext(dispatchers.io) { rows.dismissAll() } }
    }

    private companion object {
        const val STOP_MS = 5_000L
    }
}
