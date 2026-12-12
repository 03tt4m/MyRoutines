package it.matteopinna.myroutines.sync.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import it.matteopinna.myroutines.core.coroutines.AppDispatchers
import it.matteopinna.myroutines.core.storage.KeyValueStore
import it.matteopinna.myroutines.sync.calendar.CalendarCoordinator
import it.matteopinna.myroutines.sync.calendar.CopySettings
import it.matteopinna.myroutines.sync.calendar.GoogleCalendarApi
import it.matteopinna.myroutines.sync.remote.CloudException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val STOP_TIMEOUT_MS = 5_000L

internal data class TaskEventsState(
    val calendarId: String = "",
    /** The new calendar was refused, usually for a permission granted before it existed. */
    val failed: Boolean = false,
)

/** Destination for scheduled tasks. The choice is shared by every device. */
internal class TaskEventsViewModel(
    private val settings: KeyValueStore,
    private val api: GoogleCalendarApi,
    private val coordinator: CalendarCoordinator,
    private val dispatchers: AppDispatchers,
) : ViewModel() {
    private val failed = MutableStateFlow(false)
    private var creating = false

    val state: StateFlow<TaskEventsState> =
        combine(
            settings.observe(CopySettings.TASK_CALENDAR),
            failed,
        ) { calendar, refused ->
            TaskEventsState(calendar.orEmpty(), failed = refused)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), TaskEventsState())

    /** Empty [googleId] falls back to the general copy calendar. */
    fun setCalendar(googleId: String) =
        change {
            settings.put(CopySettings.TASK_CALENDAR, googleId)
            if (googleId.isNotBlank()) settings.put(CopySettings.CLEANUP, "")
        }

    fun createCalendar(title: String) {
        if (creating) return
        creating = true
        failed.value = false
        viewModelScope.launch {
            try {
                val id = withContext(dispatchers.io) { api.createCalendar(title) }
                setCalendar(id)
            } catch (_: CloudException) {
                failed.value = true
            } finally {
                creating = false
            }
        }
    }

    private fun change(action: suspend () -> Unit) {
        viewModelScope.launch {
            action()
            coordinator.request()
        }
    }
}
