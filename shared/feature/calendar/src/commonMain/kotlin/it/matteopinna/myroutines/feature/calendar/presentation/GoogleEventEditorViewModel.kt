package it.matteopinna.myroutines.feature.calendar.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.core.project.ProjectCalendarLinkRepository
import it.matteopinna.myroutines.core.project.ProjectCalendarProject
import it.matteopinna.myroutines.core.time.ZoneProvider
import it.matteopinna.myroutines.core.time.today
import it.matteopinna.myroutines.designsystem.component.EditTracker
import it.matteopinna.myroutines.designsystem.component.MessageQueue
import it.matteopinna.myroutines.designsystem.component.UserMessage
import it.matteopinna.myroutines.feature.calendar.data.CommitmentConversion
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
import it.matteopinna.myroutines.feature.calendar.resources.Res
import it.matteopinna.myroutines.feature.calendar.resources.quick_saved
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlin.time.Clock

private const val STOP_TIMEOUT_MS = 5_000L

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
    projectLinks: ProjectCalendarLinkRepository,
    conflictConfirmationSettings: ConflictConfirmationSettings,
    private val googleImports: GoogleEventImportRepository,
    conversion: CommitmentConversion,
) : ViewModel() {
    private val queue = MessageQueue()
    private val finder = ConflictFinder(events, feed, planner, zones)
    val messages = queue.messages
    val today: LocalDate = clock.today(zones.current())
    val isNew: Boolean = eventId.isBlank()
    val conflictConfirmationPolicy: StateFlow<ConflictConfirmationPolicy> =
        conflictConfirmationSettings
            .observe()
            .whileShown(ConflictConfirmationPolicy.DEFAULT)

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
    private val link = GoogleEventProject(projectLinks, conversion, mutableStored, queue, viewModelScope)
    val projects: StateFlow<List<ProjectCalendarProject>> = link.projects
    val projectId: StateFlow<String?> = link.projectId

    /** Where an existing event goes on save: its own calendar unless the user picked another one. */
    val targetCalendar: StateFlow<String?> = mutableTargetCalendar

    val calendars: StateFlow<List<GoogleCalendarRef>> =
        repository.observeWritableCalendars().whileShown(emptyList())

    private val tracker =
        EditTracker(
            combine(mutableDraft, mutableTargetCalendar) { event, calendar -> event?.to(calendar) },
            viewModelScope,
        )

    /** True when leaving the form would lose something. */
    val dirty: StateFlow<Boolean> = tracker.dirty
    private val newStartText = newStart

    init {
        viewModelScope.launch { load() }
    }

    /** "Annulla", and after a save: the form goes back to what is stored. */
    fun discard() {
        viewModelScope.launch { load() }
    }

    private suspend fun load() {
        if (isNew) {
            val slot = NewSlot.parse(newStartText)
            mutableDraft.value = newGoogleDraft(slot?.start, today, zones.current(), slot?.end)
        } else {
            val event = repository.observe(eventId).first()
            mutableStored.value = event
            mutableTargetCalendar.value = event?.calendar?.id
            mutableDraft.value = event?.event
            link.load(event)
        }
        tracker.mark(mutableDraft.value?.to(mutableTargetCalendar.value))
    }

    /**
     * What the draft overlaps and free times to move it to, as in the editor of the app's own events
     * (spec §8 conflicts). The event itself does not count; all-day drafts never clash.
     */
    val conflicts: StateFlow<ConflictCheck> =
        finder
            .follow(mutableDraft, googleRef(eventId)) { it.copy(title = "x", recurrence = Recurrence.NONE) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), ConflictCheck.NONE)

    fun moveTo(slot: TimeSlot) = update { it.movedTo(slot, zones.current()) }

    fun setTargetCalendar(calendarId: String) {
        mutableTargetCalendar.value = calendarId
    }

    fun setProject(projectId: String?) = link.set(projectId)

    fun toTask(onDone: () -> Unit) = link.toTask(onDone)

    fun update(transform: (CalendarEvent) -> CalendarEvent) = mutableDraft.update { it?.let(transform) }

    /** An independent copy in MyRoutines. */
    fun copyToApp() = copies.copy()

    /** A copy that stays linked to this Google source on this device. */
    fun importAndKeepUpdated() = copies.importAndKeepUpdated()

    /** For an occurrence of a series, the choices to offer on save; null when there is nothing to ask. */
    fun seriesScopes(): List<EditScope>? = seriesScopesFor(mutableStored.value, mutableDraft.value)

    /** [scope] matters only for an occurrence of a series. */
    fun save(scope: EditScope = EditScope.THIS, onSaved: () -> Unit) {
        val current = mutableDraft.value ?: return
        val original = mutableStored.value?.takeIf { it.occurrence }?.event
        // An occurrence left as it was has nothing to send.
        if (current == original) return onSaved()
        viewModelScope.launch {
            val outcome =
                if (isNew) {
                    repository.create(newCalendarId, current)
                } else {
                    repository.saveChange(eventId, current, original, scope, mutableTargetCalendar.value)
                }
            when (outcome) {
                is Outcome.Success -> {
                    // A change to an occurrence of a series can be taken back, but a split cannot.
                    if (original != null && !isNew &&
                        scope != EditScope.FOLLOWING
                    ) {
                        announceSaved(original, current, scope)
                    }
                    load()
                    onSaved()
                }

                is Outcome.Failure -> {
                    queue.reportGoogleFailure(outcome)
                }
            }
        }
    }

    private fun announceSaved(before: CalendarEvent, edited: CalendarEvent, scope: EditScope) {
        queue.send(
            UserMessage(Res.string.quick_saved) {
                viewModelScope.launch {
                    val back = repository.saveChange(eventId, before, edited, scope, calendarId = null)
                    if (back is Outcome.Failure) queue.reportGoogleFailure(back)
                }
            },
        )
    }

    /** Takes the event out of the app and leaves it on Google. */
    fun hide(onHidden: () -> Unit) = viewModelScope.hideEvent(repository, eventId, queue, onHidden)

    fun delete(onDeleted: () -> Unit) {
        if (isNew) onDeleted() else viewModelScope.deleteEvent(repository, eventId, queue, onDeleted)
    }

    private fun <T> Flow<T>.whileShown(initial: T): StateFlow<T> =
        stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), initial)
}
