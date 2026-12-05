package it.matteopinna.myroutines.feature.calendar.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.core.project.ProjectCalendarLinkRepository
import it.matteopinna.myroutines.core.project.ProjectCalendarProject
import it.matteopinna.myroutines.core.time.ZoneProvider
import it.matteopinna.myroutines.core.time.today
import it.matteopinna.myroutines.designsystem.component.MessageQueue
import it.matteopinna.myroutines.designsystem.component.UserMessage
import it.matteopinna.myroutines.feature.calendar.data.ConflictConfirmationSettings
import it.matteopinna.myroutines.feature.calendar.domain.CalendarEvent
import it.matteopinna.myroutines.feature.calendar.domain.CalendarFeed
import it.matteopinna.myroutines.feature.calendar.domain.ConflictCheck
import it.matteopinna.myroutines.feature.calendar.domain.ConflictConfirmationPolicy
import it.matteopinna.myroutines.feature.calendar.domain.EditScope
import it.matteopinna.myroutines.feature.calendar.domain.EventRepository
import it.matteopinna.myroutines.feature.calendar.domain.GoogleCalendarRef
import it.matteopinna.myroutines.feature.calendar.domain.GoogleEvent
import it.matteopinna.myroutines.feature.calendar.domain.GoogleEventImportRepository
import it.matteopinna.myroutines.feature.calendar.domain.GoogleEventRepository
import it.matteopinna.myroutines.feature.calendar.domain.PlannerSource
import it.matteopinna.myroutines.feature.calendar.domain.Recurrence
import it.matteopinna.myroutines.feature.calendar.domain.TimeSlot
import it.matteopinna.myroutines.feature.calendar.domain.asSeriesEdit
import it.matteopinna.myroutines.feature.calendar.domain.seriesEditScopes
import it.matteopinna.myroutines.feature.calendar.resources.Res
import it.matteopinna.myroutines.feature.calendar.resources.event_deleted
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlin.time.Clock

/**
 * A Google Calendar event: an existing one by local id ([eventId]), or a new one in [newCalendarId] starting
 * at [newStart] (ISO date-time). Saved locally at once; the calendar sync sends it to Google.
 */
class GoogleEventEditorViewModel(
    private val eventId: String,
    private val newCalendarId: String,
    newStart: String,
    private val repository: GoogleEventRepository,
    private val events: EventRepository,
    feed: CalendarFeed,
    planner: PlannerSource,
    clock: Clock,
    private val zones: ZoneProvider,
    private val projectLinks: ProjectCalendarLinkRepository,
    conflictConfirmationSettings: ConflictConfirmationSettings,
    private val googleImports: GoogleEventImportRepository,
) : ViewModel() {
    private val queue = MessageQueue()
    private val finder = ConflictFinder(events, feed, planner, zones)
    val messages = queue.messages
    val today: LocalDate = clock.today(zones.current())
    val isNew: Boolean = eventId.isBlank()
    val conflictConfirmationPolicy: StateFlow<ConflictConfirmationPolicy> =
        conflictConfirmationSettings
            .observe()
            .stateIn(
                viewModelScope,
                SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                ConflictConfirmationPolicy.DEFAULT,
            )

    private val mutableStored = MutableStateFlow<GoogleEvent?>(null)

    /** The event as Google has it (null for a new one): calendar, guests, whether it can change. */
    val stored: StateFlow<GoogleEvent?> = mutableStored

    private val mutableDraft = MutableStateFlow<CalendarEvent?>(null)
    val draft: StateFlow<CalendarEvent?> = mutableDraft

    private val mutableTargetCalendar = MutableStateFlow<String?>(null)
    private val copies =
        GoogleEventCopies(events, googleImports, mutableDraft, mutableStored, queue, viewModelScope)

    val copiedToApp: StateFlow<Boolean> = copies.copiedToApp
    val importedAndTracked: StateFlow<Boolean> = copies.importedAndTracked
    val projects: StateFlow<List<ProjectCalendarProject>> =
        projectLinks.observeProjects().stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            emptyList(),
        )
    private val mutableProjectId = MutableStateFlow<String?>(null)
    val projectId: StateFlow<String?> = mutableProjectId

    /** Where an existing event goes on save: its own calendar unless the user picked another one. */
    val targetCalendar: StateFlow<String?> = mutableTargetCalendar

    val calendars: StateFlow<List<GoogleCalendarRef>> =
        repository
            .observeWritableCalendars()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    init {
        viewModelScope.launch {
            if (isNew) {
                val start = newStart.takeIf { it.isNotBlank() }?.let(LocalDateTime::parse)
                mutableDraft.value = newGoogleDraft(start, today, zones.current())
            } else {
                val event = repository.observe(eventId).first()
                mutableStored.value = event
                mutableDraft.value = event?.event
                mutableTargetCalendar.value = event?.calendar?.id
                event?.projectReference?.let { reference ->
                    mutableProjectId.value = projectLinks.observeProjectId(reference).first()
                }
            }
        }
    }

    /**
     * What the draft overlaps and free times to move it to, as in the editor of the app's own events
     * (spec §8 conflicts). The event itself does not count; all-day drafts never clash.
     */
    val conflicts: StateFlow<ConflictCheck> =
        finder
            .follow(mutableDraft, googleRef(eventId)) { it.copy(title = "x", recurrence = Recurrence.NONE) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), ConflictCheck.NONE)

    /** Moves the draft to a proposed free time, keeping everything else. */
    fun moveTo(slot: TimeSlot) = update { it.movedTo(slot, zones.current()) }

    fun setTargetCalendar(calendarId: String) {
        mutableTargetCalendar.value = calendarId
    }

    fun setProject(projectId: String?) {
        val reference = mutableStored.value?.projectReference ?: return
        viewModelScope.launch {
            when (val outcome = projectLinks.setProject(reference, projectId)) {
                is Outcome.Success -> mutableProjectId.value = projectId
                is Outcome.Failure -> queue.reportFailure(outcome)
            }
        }
    }

    fun update(transform: (CalendarEvent) -> CalendarEvent) = mutableDraft.update { it?.let(transform) }

    /** Saves this visible Google occurrence as an independent event in MyRoutines. */
    fun copyToApp() = copies.copy()

    /** Imports the visible occurrence and keeps it linked to this Google source on this device. */
    fun importAndKeepUpdated() = copies.importAndKeepUpdated()

    /** For an occurrence of a series, the choices to offer on save; null when there is nothing to ask. */
    fun seriesScopes(): List<EditScope>? {
        val original = mutableStored.value?.takeIf { it.occurrence } ?: return null
        val edited = mutableDraft.value ?: return null
        if (edited == original.event) return null
        return seriesEditScopes(original.event, edited, ruleKnown = original.seriesRecurrence != null)
    }

    /** [scope] matters only for an occurrence of a series. */
    fun save(scope: EditScope = EditScope.THIS, onSaved: () -> Unit) {
        val current = mutableDraft.value ?: return
        val original = mutableStored.value?.takeIf { it.occurrence }?.event
        // An occurrence left as it was has nothing to send.
        if (current == original) return onSaved()
        viewModelScope.launch {
            val outcome =
                when {
                    isNew -> {
                        repository.create(newCalendarId, current)
                    }

                    original != null && scope == EditScope.ALL -> {
                        repository.updateSeries(eventId, current.asSeriesEdit(original))
                    }

                    else -> {
                        val single = current.copy(recurrence = Recurrence.NONE)
                        repository.update(eventId, single, mutableTargetCalendar.value)
                    }
                }
            when (outcome) {
                is Outcome.Success -> onSaved()
                is Outcome.Failure -> queue.reportGoogleFailure(outcome)
            }
        }
    }

    fun delete(onDeleted: () -> Unit) {
        if (isNew) return onDeleted()
        viewModelScope.launch {
            val outcome = repository.delete(eventId)
            if (outcome is Outcome.Failure) return@launch queue.reportFailure(outcome)
            queue.send(
                UserMessage(Res.string.event_deleted) {
                    viewModelScope.launch { queue.reportFailure(repository.undoDelete(eventId)) }
                },
            )
            onDeleted()
        }
    }

    private companion object {
        const val STOP_TIMEOUT_MS = 5_000L
    }
}
