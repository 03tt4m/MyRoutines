package it.matteopinna.myroutines.feature.calendar.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import it.matteopinna.myroutines.core.error.AppError
import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.core.project.ProjectCalendarEventReference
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
import it.matteopinna.myroutines.feature.calendar.domain.EventOrigin
import it.matteopinna.myroutines.feature.calendar.domain.EventRepository
import it.matteopinna.myroutines.feature.calendar.domain.GoogleCalendarRef
import it.matteopinna.myroutines.feature.calendar.domain.GoogleEvent
import it.matteopinna.myroutines.feature.calendar.domain.GoogleEventImportRepository
import it.matteopinna.myroutines.feature.calendar.domain.GoogleEventRepository
import it.matteopinna.myroutines.feature.calendar.domain.PlannerSource
import it.matteopinna.myroutines.feature.calendar.domain.Recurrence
import it.matteopinna.myroutines.feature.calendar.domain.TimeSlot
import it.matteopinna.myroutines.feature.calendar.domain.withAllDay
import it.matteopinna.myroutines.feature.calendar.domain.withSeriesStart
import it.matteopinna.myroutines.feature.calendar.domain.withStart
import it.matteopinna.myroutines.feature.calendar.resources.Res
import it.matteopinna.myroutines.feature.calendar.resources.error_end
import it.matteopinna.myroutines.feature.calendar.resources.error_title
import it.matteopinna.myroutines.feature.calendar.resources.event_deleted
import it.matteopinna.myroutines.feature.calendar.resources.google_untitled
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime
import org.jetbrains.compose.resources.getString
import kotlin.time.Clock
import kotlin.time.Duration.Companion.hours

/**
 * A Google Calendar event: an existing one by local id ([eventId]), or a new one in [newCalendarId] starting
 * at [newStart] (ISO date-time). Saved locally at once; the calendar sync sends it to Google.
 */
@OptIn(ExperimentalCoroutinesApi::class)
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
    private val mutableCopiedToApp = MutableStateFlow(false)

    val copiedToApp: StateFlow<Boolean> = mutableCopiedToApp
    val importedAndTracked: StateFlow<Boolean> =
        mutableStored
            .filterNotNull()
            .flatMapLatest { stored ->
                stored.projectReference?.let(googleImports::observeTracked) ?: flowOf(false)
            }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), false)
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
                mutableDraft.value = newEvent(newStart.takeIf { it.isNotBlank() }?.let(LocalDateTime::parse))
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

    private fun newEvent(start: LocalDateTime?): CalendarEvent {
        val zone = zones.current()
        val begin = start ?: LocalDateTime(today, LocalTime(9, 0))
        val end = begin.toInstant(zone).plus(1.hours).toLocalDateTime(zone)
        return CalendarEvent(
            id = "",
            title = "",
            startDate = begin.date,
            startTime = begin.time,
            endDate = end.date,
            endTime = end.time,
            timeZone = zone,
        )
    }

    private val mutableWholeSeries = MutableStateFlow(false)

    /** For an occurrence: the change goes to the whole series (title, place, notes, date, times and rule). */
    val wholeSeries: StateFlow<Boolean> = mutableWholeSeries

    fun setWholeSeries(whole: Boolean) {
        mutableWholeSeries.value = whole
        val stored = mutableStored.value?.event ?: return
        update {
            if (whole) {
                it.copy(
                    startDate = stored.startDate,
                    endDate = stored.endDate,
                    recurrence = stored.recurrence,
                )
            } else {
                it.copy(startDate = stored.startDate, endDate = stored.endDate, recurrence = stored.recurrence)
            }
        }
    }

    /**
     * What the draft overlaps and free times to move it to, as in the editor of the app's own events
     * (spec §8 conflicts). The event itself does not count; all-day drafts never clash.
     */
    @OptIn(FlowPreview::class)
    val conflicts: StateFlow<ConflictCheck> =
        mutableDraft
            .filterNotNull()
            .map { it.copy(title = "x", recurrence = Recurrence.NONE) }
            .distinctUntilChanged()
            .debounce(CONFLICT_DEBOUNCE_MS)
            .flatMapLatest { probe -> finder.observe(probe, googleRef(eventId)) }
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
    fun copyToApp() {
        val event = mutableDraft.value ?: return
        if (mutableCopiedToApp.value || mutableStored.value?.masked == true) return
        viewModelScope.launch {
            val snapshot =
                event.copy(
                    id = "",
                    title = event.title.ifBlank { getString(Res.string.google_untitled) },
                    recurrence = Recurrence.NONE,
                    excludedDates = emptySet(),
                    origin = EventOrigin.USER,
                )
            when (val outcome = events.save(snapshot)) {
                is Outcome.Success -> mutableCopiedToApp.value = true
                is Outcome.Failure -> queue.reportFailure(outcome)
            }
        }
    }

    /** Imports the visible occurrence and keeps it linked to this Google source on this device. */
    fun importAndKeepUpdated() {
        val event = mutableDraft.value ?: return
        val stored = mutableStored.value ?: return
        val reference = stored.projectReference ?: return
        if (stored.masked || importedAndTracked.value) return
        viewModelScope.launch {
            val snapshot =
                event.copy(
                    id = "",
                    title = event.title.ifBlank { getString(Res.string.google_untitled) },
                    recurrence = Recurrence.NONE,
                    excludedDates = emptySet(),
                    origin = EventOrigin.USER,
                )
            when (val outcome = googleImports.importAndTrack(snapshot, reference)) {
                is Outcome.Success -> Unit
                is Outcome.Failure -> queue.reportFailure(outcome)
            }
        }
    }

    fun setAllDay(allDay: Boolean) = update { it.withAllDay(allDay) }

    fun setStart(date: LocalDate, time: LocalTime?) = update { it.withStart(date, time) }

    /** Moving the selected occurrence moves the whole series by the same number of days. */
    fun setSeriesStart(date: LocalDate, time: LocalTime?) = update { it.withSeriesStart(date, time) }

    fun setEnd(date: LocalDate, time: LocalTime?) = update { it.copy(endDate = date, endTime = time ?: it.endTime) }

    fun save(onSaved: () -> Unit) {
        val current = mutableDraft.value ?: return
        viewModelScope.launch {
            val outcome =
                if (isNew) {
                    repository.create(newCalendarId, current)
                } else if (mutableWholeSeries.value && mutableStored.value?.occurrence == true) {
                    repository.updateSeries(eventId, current)
                } else {
                    repository.update(eventId, current.copy(recurrence = Recurrence.NONE), mutableTargetCalendar.value)
                }
            when (outcome) {
                is Outcome.Success -> onSaved()
                is Outcome.Failure -> report(outcome)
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

    private fun report(outcome: Outcome.Failure) {
        val error = outcome.error as? AppError.Validation ?: return queue.reportFailure(outcome)
        queue.send(UserMessage(if (error.field == "title") Res.string.error_title else Res.string.error_end))
    }

    private companion object {
        const val STOP_TIMEOUT_MS = 5_000L
        const val CONFLICT_DEBOUNCE_MS = 150L
    }
}
