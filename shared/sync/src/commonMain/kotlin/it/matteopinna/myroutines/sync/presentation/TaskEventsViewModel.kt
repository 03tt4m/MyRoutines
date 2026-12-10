package it.matteopinna.myroutines.sync.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import it.matteopinna.myroutines.core.coroutines.AppDispatchers
import it.matteopinna.myroutines.core.storage.KeyValueStore
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import it.matteopinna.myroutines.sync.calendar.CalendarCoordinator
import it.matteopinna.myroutines.sync.calendar.CopySettings
import it.matteopinna.myroutines.sync.calendar.EventCopies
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

/** A named label of the chosen calendar, as a colour of the task events. */
internal data class TaskLabelColor(
    val value: String,
    val name: String,
    val argb: Int,
)

internal data class TaskEventsState(
    val calendarId: String = "",
    val prefix: String = CopySettings.DEFAULT_TASK_PREFIX,
    val color: String = "",
    val labels: List<TaskLabelColor> = emptyList(),
    /** The new calendar was refused, usually for a permission granted before it existed. */
    val failed: Boolean = false,
)

/** Settings, Google Calendar, task events (ADR 0048). The choices are the same on every device. */
internal class TaskEventsViewModel(
    private val settings: KeyValueStore,
    database: MyRoutinesDatabase,
    private val api: GoogleCalendarApi,
    private val coordinator: CalendarCoordinator,
    private val dispatchers: AppDispatchers,
) : ViewModel() {
    private val failed = MutableStateFlow(false)
    private var creating = false

    private val choices =
        combine(
            settings.observe(CopySettings.TASK_CALENDAR),
            settings.observe(CopySettings.TASK_PREFIX),
            settings.observe(CopySettings.TASK_COLOR),
        ) { calendar, prefix, color ->
            TaskEventsState(calendar.orEmpty(), prefix ?: CopySettings.DEFAULT_TASK_PREFIX, color.orEmpty())
        }

    val state: StateFlow<TaskEventsState> =
        combine(
            choices,
            database.googleCalendarQueries
                .selectCalendars()
                .asFlow()
                .mapToList(dispatchers.io),
            database.googleLabelQueries
                .selectAllLabels()
                .asFlow()
                .mapToList(dispatchers.io),
            failed,
        ) { choice, calendars, labels, refused ->
            val own = calendars.firstOrNull { it.google_id == choice.calendarId }?.id
            val named =
                labels
                    .filter { it.calendar_id == own && it.name.isNotBlank() }
                    .map { TaskLabelColor(EventCopies.LABEL_COLOR + it.label_id, it.name, it.color.toInt()) }
            choice.copy(labels = named, failed = refused)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), TaskEventsState())

    /** Empty [googleId] turns the task events off and removes them. */
    fun setCalendar(googleId: String) =
        change {
            // A label belongs to its calendar.
            if (state.value.color.startsWith(EventCopies.LABEL_COLOR)) settings.put(CopySettings.TASK_COLOR, "")
            settings.put(CopySettings.TASK_CALENDAR, googleId)
            if (googleId.isNotBlank()) settings.put(CopySettings.CLEANUP, "")
        }

    fun setPrefix(prefix: String) = change { settings.put(CopySettings.TASK_PREFIX, prefix) }

    fun setColor(color: String) = change { settings.put(CopySettings.TASK_COLOR, color) }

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
