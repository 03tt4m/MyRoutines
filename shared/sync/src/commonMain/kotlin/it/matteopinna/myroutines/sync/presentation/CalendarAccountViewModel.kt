package it.matteopinna.myroutines.sync.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import it.matteopinna.myroutines.core.coroutines.AppDispatchers
import it.matteopinna.myroutines.database.Google_calendar
import it.matteopinna.myroutines.designsystem.component.MessageQueue
import it.matteopinna.myroutines.sync.auth.SignInCancelled
import it.matteopinna.myroutines.sync.calendar.CalendarConflict
import it.matteopinna.myroutines.sync.calendar.CalendarConsent
import it.matteopinna.myroutines.sync.calendar.CalendarCoordinator
import it.matteopinna.myroutines.sync.calendar.CalendarPrivacy
import it.matteopinna.myroutines.sync.calendar.CalendarStatus
import it.matteopinna.myroutines.sync.calendar.GoogleCalendarSettingsStore
import it.matteopinna.myroutines.sync.calendar.GoogleEventImportSync
import it.matteopinna.myroutines.sync.calendar.GoogleImportConflict
import it.matteopinna.myroutines.sync.resources.Res
import it.matteopinna.myroutines.sync.resources.calendar_connect_failed
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Settings, "Google Calendar": connection, calendars and what the app does with each, versions set aside. */
class CalendarAccountViewModel(
    private val coordinator: CalendarCoordinator,
    private val store: GoogleCalendarSettingsStore,
    private val dispatchers: AppDispatchers,
    private val importSync: GoogleEventImportSync,
) : ViewModel() {
    val status: StateFlow<CalendarStatus> = coordinator.status
    val messages = MessageQueue()

    val calendars: StateFlow<List<Google_calendar>> =
        store.observeCalendars().stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_MS), emptyList())

    val pending: StateFlow<Long> =
        store.observePending().stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_MS), 0)

    val blocked: StateFlow<Long> =
        store.observeBlockedPending().stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_MS), 0)

    val conflicts: StateFlow<List<CalendarConflict>> =
        store.observeConflicts().stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_MS), emptyList())

    val importedConflicts: StateFlow<List<GoogleImportConflict>> =
        store.observeImportConflicts().stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_MS), emptyList())

    private val _connecting = MutableStateFlow(false)
    val connecting: StateFlow<Boolean> = _connecting.asStateFlow()

    fun connect(consent: CalendarConsent) {
        if (_connecting.value) return
        _connecting.value = true
        viewModelScope.launch {
            try {
                coordinator.connect(consent)
            } catch (error: CancellationException) {
                throw error
            } catch (_: SignInCancelled) {
                // Closed the consent screen: nothing to say.
            } catch (
                @Suppress("TooGenericExceptionCaught") error: Exception,
            ) {
                messages.send(googleFailure(error, Res.string.calendar_connect_failed))
            } finally {
                _connecting.value = false
            }
        }
    }

    fun disconnect() {
        viewModelScope.launch { coordinator.disconnect() }
    }

    fun refresh() = coordinator.request()

    fun setOptions(
        calendar: Google_calendar,
        selected: Boolean = calendar.selected == 1L,
        writable: Boolean = calendar.writable == 1L,
        inPlanner: Boolean = calendar.in_planner == 1L,
        privacy: CalendarPrivacy = CalendarPrivacy.valueOf(calendar.privacy),
    ) {
        viewModelScope.launch {
            store.setOptions(calendar.id, selected, writable, inPlanner, privacy)
            if (selected && calendar.selected == 0L) coordinator.request()
        }
    }

    /** Puts the set-aside version back as a local change: it goes to Google at the next pass. */
    fun applyMine(conflict: CalendarConflict) {
        viewModelScope.launch {
            store.applyMine(conflict.eventId)
            coordinator.request()
        }
    }

    /** Keeps what Google has. A version that exists only here (deleted on Google) goes away. */
    fun discard(conflict: CalendarConflict) {
        viewModelScope.launch { store.discard(conflict.eventId) }
    }

    fun useImportedGoogleVersion(conflict: GoogleImportConflict) {
        viewModelScope.launch {
            withContext(dispatchers.io) { importSync.useGoogleVersion(conflict.eventId) }
        }
    }

    fun keepImportedAppVersion(conflict: GoogleImportConflict) {
        viewModelScope.launch {
            withContext(dispatchers.io) { importSync.keepAppVersion(conflict.eventId) }
        }
    }

    private companion object {
        const val STOP_MS = 5_000L
    }
}
