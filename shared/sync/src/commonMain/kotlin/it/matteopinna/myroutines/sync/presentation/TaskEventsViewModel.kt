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
    /** Put before the title of the tasks on Calendar; empty while off (decision 9a). */
    val prefix: String = "",
    /** Google colorId of the tasks without a project colour; empty for none. */
    val colorId: String = "",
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
            settings.observe(CopySettings.TASK_PREFIX),
            settings.observe(CopySettings.TASK_COLOR),
            failed,
        ) { calendar, prefix, color, refused ->
            TaskEventsState(calendar.orEmpty(), prefix.orEmpty(), color.orEmpty(), failed = refused)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), TaskEventsState())

    /** Empty [googleId] falls back to the general copy calendar. */
    fun setCalendar(googleId: String) =
        change {
            settings.put(CopySettings.TASK_CALENDAR, googleId)
            if (googleId.isNotBlank()) settings.put(CopySettings.CLEANUP, "")
        }

    /** Empty [prefix] turns the text off. */
    fun setPrefix(prefix: String) = change { settings.put(CopySettings.TASK_PREFIX, prefix) }

    /** Empty [colorId]: the project's colour, or the category's, or the calendar's. */
    fun setColor(colorId: String) = change { settings.put(CopySettings.TASK_COLOR, colorId) }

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
