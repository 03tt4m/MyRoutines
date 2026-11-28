package it.matteopinna.myroutines.sync.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import app.cash.sqldelight.coroutines.mapToOne
import it.matteopinna.myroutines.core.coroutines.AppDispatchers
import it.matteopinna.myroutines.database.Google_calendar
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import it.matteopinna.myroutines.database.SelectGoogleConflicts
import it.matteopinna.myroutines.designsystem.component.MessageQueue
import it.matteopinna.myroutines.sync.auth.SignInCancelled
import it.matteopinna.myroutines.sync.calendar.CalendarConsent
import it.matteopinna.myroutines.sync.calendar.CalendarCoordinator
import it.matteopinna.myroutines.sync.calendar.CalendarStatus
import it.matteopinna.myroutines.sync.calendar.ConflictReason
import it.matteopinna.myroutines.sync.calendar.GoogleCalendarSync
import it.matteopinna.myroutines.sync.calendar.GoogleEventImportSync
import it.matteopinna.myroutines.sync.resources.Res
import it.matteopinna.myroutines.sync.resources.calendar_connect_failed
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import kotlin.time.Clock

/** How much of a calendar's events the app shows (spec C6 privacy levels). */
enum class CalendarPrivacy { FULL, TITLE, BUSY }

/** A local version of a Google event that was set aside, as the settings list shows it. */
data class CalendarConflict(
    val eventId: String,
    val title: String,
    val calendar: String,
    val reason: ConflictReason,
)

/** A Google source changed after its internal copy was edited in MyRoutines. */
data class GoogleImportConflict(
    val eventId: String,
    val localTitle: String,
    val googleTitle: String,
    val calendar: String,
)

/** Settings, "Google Calendar": connection, calendars and what the app does with each, versions set aside. */
class CalendarAccountViewModel(
    private val coordinator: CalendarCoordinator,
    private val database: MyRoutinesDatabase,
    private val dispatchers: AppDispatchers,
    private val clock: Clock,
    private val importSync: GoogleEventImportSync,
) : ViewModel() {
    private val queries get() = database.googleCalendarQueries

    val status: StateFlow<CalendarStatus> = coordinator.status
    val messages = MessageQueue()

    val calendars: StateFlow<List<Google_calendar>> =
        queries
            .selectCalendars()
            .asFlow()
            .mapToList(dispatchers.io)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_MS), emptyList())

    val pending: StateFlow<Long> =
        queries
            .countPending()
            .asFlow()
            .mapToOne(dispatchers.io)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_MS), 0)

    val conflicts: StateFlow<List<CalendarConflict>> =
        queries
            .selectGoogleConflicts()
            .asFlow()
            .mapToList(dispatchers.io)
            .map { rows -> rows.map { it.toConflict() } }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_MS), emptyList())

    val importedConflicts: StateFlow<List<GoogleImportConflict>> =
        queries
            .selectGoogleEventImportConflicts()
            .asFlow()
            .mapToList(dispatchers.io)
            .map { rows ->
                rows.map {
                    GoogleImportConflict(
                        eventId = it.calendar_event_id,
                        localTitle = it.local_title,
                        googleTitle = it.conflict_title.orEmpty(),
                        calendar = it.calendar_title ?: it.google_calendar_id,
                    )
                }
            }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_MS), emptyList())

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
            } catch (error: Exception) {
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
            withContext(dispatchers.io) {
                queries.setCalendarOptions(
                    selected.toLong(),
                    writable.toLong(),
                    inPlanner.toLong(),
                    privacy.name,
                    clock.now().toEpochMilliseconds(),
                    calendar.id,
                )
            }
            if (selected && calendar.selected == 0L) coordinator.request()
        }
    }

    /** Puts the set-aside version back as a local change: it goes to Google at the next pass. */
    fun applyMine(conflict: CalendarConflict) {
        viewModelScope.launch {
            withContext(dispatchers.io) {
                database.transaction {
                    val row = queries.selectGoogleEvent(conflict.eventId).executeAsOneOrNull() ?: return@transaction
                    val saved = row.conflict?.let { Json.parseToJsonElement(it).jsonObject } ?: return@transaction
                    val pending =
                        when {
                            row.google_id == null -> GoogleCalendarSync.PENDING_CREATE

                            saved.text(
                                "pending",
                            ) == GoogleCalendarSync.PENDING_DELETE -> GoogleCalendarSync.PENDING_DELETE

                            else -> GoogleCalendarSync.PENDING_UPDATE
                        }
                    queries.updateLocal(
                        title = saved.text("title").orEmpty(),
                        notes = saved.text("notes").orEmpty(),
                        location = saved.text("location").orEmpty(),
                        start_at = saved.number("startAt") ?: row.start_at,
                        end_at = saved.number("endAt") ?: row.end_at,
                        start_date = saved.text("startDate"),
                        end_date = saved.text("endDate"),
                        time_zone = saved.text("timeZone"),
                        pending = pending,
                        updated_at = clock.now().toEpochMilliseconds(),
                        id = row.id,
                    )
                    queries.setConflict(null, row.id)
                }
            }
            coordinator.request()
        }
    }

    /** Keeps what Google has. A version that exists only here (deleted on Google) goes away. */
    fun discard(conflict: CalendarConflict) {
        viewModelScope.launch {
            withContext(dispatchers.io) {
                database.transaction {
                    val row = queries.selectGoogleEvent(conflict.eventId).executeAsOneOrNull() ?: return@transaction
                    if (row.google_id == null && row.pending == null) {
                        queries.deleteEvent(row.id)
                    } else {
                        queries.setConflict(null, row.id)
                    }
                }
            }
        }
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

    private fun SelectGoogleConflicts.toConflict(): CalendarConflict {
        val reason =
            runCatching { Json.parseToJsonElement(conflict.orEmpty()).jsonObject.text("reason") }
                .getOrNull()
                ?.let { name -> ConflictReason.entries.firstOrNull { it.name == name } }
                ?: ConflictReason.EDITED_ON_GOOGLE
        return CalendarConflict(id, title, calendar_title, reason)
    }

    private fun JsonObject.text(name: String): String? =
        (this[name] as? kotlinx.serialization.json.JsonPrimitive)?.takeIf { it.isString }?.content

    private fun JsonObject.number(name: String): Long? = this[name]?.jsonPrimitive?.longOrNull

    private fun Boolean.toLong(): Long = if (this) 1L else 0L

    private companion object {
        const val STOP_MS = 5_000L
    }
}
