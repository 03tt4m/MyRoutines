package it.matteopinna.myroutines.feature.calendar.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.core.inbox.InboxDraft
import it.matteopinna.myroutines.core.project.ProjectCalendarEventReference
import it.matteopinna.myroutines.core.project.ProjectCalendarLinkRepository
import it.matteopinna.myroutines.core.project.ProjectCalendarProject
import it.matteopinna.myroutines.core.time.ZoneProvider
import it.matteopinna.myroutines.core.time.today
import it.matteopinna.myroutines.designsystem.component.EditTracker
import it.matteopinna.myroutines.designsystem.component.MessageQueue
import it.matteopinna.myroutines.designsystem.component.UserMessage
import it.matteopinna.myroutines.feature.calendar.data.ConflictConfirmationSettings
import it.matteopinna.myroutines.feature.calendar.domain.CalendarEvent
import it.matteopinna.myroutines.feature.calendar.domain.CalendarFeed
import it.matteopinna.myroutines.feature.calendar.domain.ConflictCheck
import it.matteopinna.myroutines.feature.calendar.domain.ConflictConfirmationPolicy
import it.matteopinna.myroutines.feature.calendar.domain.EditScope
import it.matteopinna.myroutines.feature.calendar.domain.EventRepository
import it.matteopinna.myroutines.feature.calendar.domain.Frequency
import it.matteopinna.myroutines.feature.calendar.domain.PlannerSource
import it.matteopinna.myroutines.feature.calendar.domain.TaskTarget
import it.matteopinna.myroutines.feature.calendar.domain.TaskTargets
import it.matteopinna.myroutines.feature.calendar.domain.TimeSlot
import it.matteopinna.myroutines.feature.calendar.resources.Res
import it.matteopinna.myroutines.notifications.data.ReminderSettings
import it.matteopinna.myroutines.notifications.domain.ReminderAnchor
import it.matteopinna.myroutines.notifications.domain.ReminderRepository
import it.matteopinna.myroutines.notifications.domain.ReminderSpec
import it.matteopinna.myroutines.notifications.domain.ReminderTarget
import it.matteopinna.myroutines.notifications.domain.ReminderTargetType
import kotlinx.coroutines.FlowPreview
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
import kotlin.time.Clock

private const val STOP_TIMEOUT_MS = 5_000L

/**
 * One event. A new event starts at [newStart] (ISO date-time); an existing one opens on the occurrence
 * that was tapped ([occurrence], ISO date), so a series is edited where the user sees it.
 */
class EventEditorViewModel(
    private val eventId: String,
    occurrence: String,
    newStart: String,
    private val events: EventRepository,
    targets: TaskTargets,
    feed: CalendarFeed,
    planner: PlannerSource,
    clock: Clock,
    private val zones: ZoneProvider,
    private val reminderRepository: ReminderRepository,
    reminderSettings: ReminderSettings,
    private val projectLinks: ProjectCalendarLinkRepository,
    conflictConfirmationSettings: ConflictConfirmationSettings,
    prefill: InboxDraft? = null,
) : ViewModel() {
    private val queue = MessageQueue()
    private val finder = ConflictFinder(events, feed, planner, zones)
    val messages = queue.messages
    private val writes = EventEditorWrites(events, projectLinks, reminderRepository, queue)
    val today: LocalDate = clock.today(zones.current())
    private val drafts = EventDrafts(today, zones, prefill)
    val isNew: Boolean = eventId.isBlank()
    val conflictConfirmationPolicy: StateFlow<ConflictConfirmationPolicy> =
        conflictConfirmationSettings
            .observe()
            .whileShown(ConflictConfirmationPolicy.DEFAULT)
    private val occurrenceDay: LocalDate? = occurrence.takeIf { it.isNotBlank() }?.let(LocalDate::parse)

    /** The stored series, kept to undo a delete and to know whether to ask which occurrences change. */
    private var series: CalendarEvent? = null
    private val mutableDraft = MutableStateFlow<CalendarEvent?>(null)
    val draft: StateFlow<CalendarEvent?> = mutableDraft

    val isRecurring: Boolean get() = series?.recurrence?.repeats == true

    /** Kept with the draft and saved with it: a new event has no id until "Salva". */
    private val mutableReminders = MutableStateFlow<List<ReminderSpec>>(emptyList())
    val reminders: StateFlow<List<ReminderSpec>> = mutableReminders
    val projects: StateFlow<List<ProjectCalendarProject>> =
        projectLinks.observeProjects().whileShown(emptyList())
    private val mutableProjectId = MutableStateFlow(prefill?.projectId)
    val projectId: StateFlow<String?> = mutableProjectId

    val tasks: StateFlow<List<TaskTarget>> =
        targets.observeOpen().whileShown(emptyList())

    /**
     * What the draft overlaps (events, Google events, blocks, routines), how much it matters and free times
     * to move it to (spec §8 conflicts). Other occurrences of the same series do not count; all-day drafts
     * never clash.
     */
    val conflicts: StateFlow<ConflictCheck> =
        finder
            .follow(mutableDraft, eventRef(eventId)) {
                it.copy(title = "x", recurrence = it.recurrence.copy(frequency = Frequency.NONE))
            }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), ConflictCheck.NONE)

    fun moveTo(slot: TimeSlot) = update { it.movedTo(slot, zones.current()) }

    private val loader = EventFormLoader(events, projectLinks, reminderRepository, reminderSettings, drafts)
    private val tracker =
        EditTracker(
            combine(mutableDraft, mutableReminders, mutableProjectId) { event, specs, project ->
                event?.let { EventForm(it, specs, project) }
            },
            viewModelScope,
        )

    /** True when leaving the form would lose something. */
    val dirty: StateFlow<Boolean> = tracker.dirty

    init {
        viewModelScope.launch { load(newStart, prefill?.projectId) }
    }

    private val newStartText = newStart
    private val prefillProject = prefill?.projectId

    /** "Annulla", and after a save: the form goes back to what is stored. */
    fun discard() {
        viewModelScope.launch { load(newStartText, prefillProject) }
    }

    private suspend fun load(newStart: String, newProject: String?) {
        val loaded = loader.load(eventId, newStart, occurrenceDay, newProject)
        series = loaded.series
        mutableReminders.value = loaded.reminders
        mutableProjectId.value = loaded.projectId
        mutableDraft.value = loaded.event
        tracker.mark(loaded.event?.let { EventForm(it, loaded.reminders, loaded.projectId) })
    }

    fun update(transform: (CalendarEvent) -> CalendarEvent) = mutableDraft.update { it?.let(transform) }

    fun setReminders(specs: List<ReminderSpec>) {
        mutableReminders.value = specs
    }

    fun setProject(id: String?) {
        mutableProjectId.value = id
    }

    /** [scope] matters only for an occurrence of a series. */
    fun save(scope: EditScope, onSaved: (String) -> Unit) {
        val current = mutableDraft.value ?: return
        viewModelScope.launch {
            val outcome = writes.persist(current, eventId, isRecurring, occurrenceDay, scope)
            when (outcome) {
                is Outcome.Success -> {
                    // The id now holding the edit: a detached occurrence or a split series gets the reminders.
                    val referenceId = if (isNew) outcome.value else eventId
                    val project = mutableProjectId.value
                    val master = series.takeIf { isRecurring && occurrenceDay != null }
                    if (writes.attach(referenceId, outcome.value, project, reminders.value, !current.allDay)) {
                        master?.let { writes.announceSaved(it, outcome.value, viewModelScope) }
                        load(newStartText, prefillProject)
                        onSaved(outcome.value)
                    }
                }

                is Outcome.Failure -> {
                    writes.report(outcome)
                }
            }
        }
    }

    fun delete(scope: EditScope, onDeleted: () -> Unit) {
        if (isNew) return onDeleted()
        val before = series ?: return
        viewModelScope.launch {
            val outcome = events.delete(eventId, occurrenceDay, scope)
            if (outcome is Outcome.Failure) return@launch queue.reportFailure(outcome)
            writes.announceDeleted(eventId, before, viewModelScope)
            onDeleted()
        }
    }

    /** A Planner block for a goal: its time goes into the activity log and counts for the goal, once per occurrence. */
    fun markGoalBlockDone() {
        if (isNew || series?.goalId == null) return
        val day = occurrenceDay ?: series?.startDate ?: return
        viewModelScope.launch { writes.logGoalBlock(eventId, day) }
    }

    private fun <T> Flow<T>.whileShown(initial: T): StateFlow<T> =
        stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), initial)
}
