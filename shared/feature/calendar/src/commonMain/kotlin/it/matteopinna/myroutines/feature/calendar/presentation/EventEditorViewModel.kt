package it.matteopinna.myroutines.feature.calendar.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import it.matteopinna.myroutines.core.error.AppError
import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.core.inbox.InboxDraft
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
import it.matteopinna.myroutines.feature.calendar.domain.EditScope
import it.matteopinna.myroutines.feature.calendar.domain.EventKind
import it.matteopinna.myroutines.feature.calendar.domain.EventRepository
import it.matteopinna.myroutines.feature.calendar.domain.Frequency
import it.matteopinna.myroutines.feature.calendar.domain.PlannerSource
import it.matteopinna.myroutines.feature.calendar.domain.Presence
import it.matteopinna.myroutines.feature.calendar.domain.TaskTarget
import it.matteopinna.myroutines.feature.calendar.domain.TaskTargets
import it.matteopinna.myroutines.feature.calendar.domain.TimeSlot
import it.matteopinna.myroutines.feature.calendar.domain.withAllDay
import it.matteopinna.myroutines.feature.calendar.domain.withStart
import it.matteopinna.myroutines.feature.calendar.resources.Res
import it.matteopinna.myroutines.feature.calendar.resources.error_days
import it.matteopinna.myroutines.feature.calendar.resources.error_end
import it.matteopinna.myroutines.feature.calendar.resources.error_interval
import it.matteopinna.myroutines.feature.calendar.resources.error_title
import it.matteopinna.myroutines.feature.calendar.resources.error_until
import it.matteopinna.myroutines.feature.calendar.resources.event_deleted
import it.matteopinna.myroutines.feature.calendar.resources.event_goal_logged
import it.matteopinna.myroutines.notifications.data.ReminderSettings
import it.matteopinna.myroutines.notifications.domain.ReminderAnchor
import it.matteopinna.myroutines.notifications.domain.ReminderRepository
import it.matteopinna.myroutines.notifications.domain.ReminderSpec
import it.matteopinna.myroutines.notifications.domain.ReminderTarget
import it.matteopinna.myroutines.notifications.domain.ReminderTargetType
import it.matteopinna.myroutines.notifications.domain.fitTo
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
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.plus
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock
import kotlin.time.Duration.Companion.hours

private const val STOP_TIMEOUT_MS = 5_000L
private const val CONFLICT_DEBOUNCE_MS = 150L
private const val DEFAULT_START_HOUR = 9

/**
 * One event. A new event starts at [newStart] (ISO date-time); an existing one opens on the occurrence
 * that was tapped ([occurrence], ISO date), so a series is edited where the user sees it.
 */
@OptIn(ExperimentalCoroutinesApi::class)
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
    private val prefill: InboxDraft? = null,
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
        projectLinks.observeProjects().stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            emptyList(),
        )
    private val mutableProjectId = MutableStateFlow(prefill?.projectId)
    val projectId: StateFlow<String?> = mutableProjectId

    val tasks: StateFlow<List<TaskTarget>> =
        targets.observeOpen().stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    /**
     * What the draft overlaps (events, Google events, blocks, routines), how much it matters and free times
     * to move it to (spec §8 conflicts). Other occurrences of the same series do not count; all-day drafts
     * never clash.
     */
    @OptIn(FlowPreview::class)
    val conflicts: StateFlow<ConflictCheck> =
        mutableDraft
            .filterNotNull()
            .map { it.copy(title = "x", recurrence = it.recurrence.copy(frequency = Frequency.NONE)) }
            .distinctUntilChanged()
            .debounce(CONFLICT_DEBOUNCE_MS)
            .flatMapLatest { probe -> finder.observe(probe, eventRef(eventId)) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), ConflictCheck.NONE)

    /** Moves the draft to a proposed free time, keeping everything else. */
    fun moveTo(slot: TimeSlot) = update { it.movedTo(slot, zones.current()) }

    init {
        viewModelScope.launch {
            val stored = if (isNew) null else events.observe(eventId).first()
            series = stored
            if (stored != null) {
                mutableProjectId.value =
                    projectLinks.observeProjectId(ProjectCalendarEventReference.internal(eventId)).first()
            }
            mutableDraft.value =
                if (isNew) {
                    newEvent(newStart.takeIf { it.isNotBlank() }?.let(LocalDateTime::parse) ?: prefill?.start())
                } else {
                    stored?.atOccurrence(occurrenceDay)
                }
            mutableReminders.value =
                if (isNew) {
                    reminderSettings
                        .current()
                        .eventDefaultMinutes
                        ?.let {
                            listOf(
                                ReminderSpec(ReminderAnchor.START, it),
                            )
                        }.orEmpty()
                } else {
                    reminderRepository.observe(ReminderTarget(ReminderTargetType.EVENT, eventId)).first()
                }
        }
    }

    private fun newEvent(start: LocalDateTime?): CalendarEvent {
        val zone = zones.current()
        val begin = start ?: LocalDateTime(today, LocalTime(DEFAULT_START_HOUR, 0))
        val end = begin.toInstant(zone).plus(1.hours).toLocalDateTime(zone)
        return CalendarEvent(
            id = "",
            title = prefill?.title.orEmpty(),
            notes = prefill?.notes.orEmpty(),
            startDate = begin.date,
            startTime = begin.time,
            endDate = end.date,
            endTime = end.time,
            timeZone = zone,
        )
    }

    /** The recognised day and time of a suggestion; a missing half takes the default of a new event. */
    private fun InboxDraft.start(): LocalDateTime? {
        if (date == null && time == null) return null
        return LocalDateTime(date ?: today, time ?: LocalTime(DEFAULT_START_HOUR, 0))
    }

    /** Shows a series at the tapped occurrence, keeping its length. */
    private fun CalendarEvent.atOccurrence(day: LocalDate?): CalendarEvent {
        if (day == null || day == startDate) return this
        return copy(startDate = day, endDate = day.plus(spanDays, DateTimeUnit.DAY))
    }

    fun update(transform: (CalendarEvent) -> CalendarEvent) = mutableDraft.update { it?.let(transform) }

    fun setReminders(specs: List<ReminderSpec>) {
        mutableReminders.value = specs
    }

    fun setProject(id: String?) {
        mutableProjectId.value = id
    }

    fun setAllDay(allDay: Boolean) = update { it.withAllDay(allDay) }

    /** Moving the start keeps the length, as in every calendar. */
    fun setStart(date: LocalDate, time: LocalTime?) = update { it.withStart(date, time) }

    fun setEnd(date: LocalDate, time: LocalTime?) = update { it.copy(endDate = date, endTime = time ?: it.endTime) }

    fun setKind(kind: EventKind) =
        update {
            it.copy(
                kind = kind,
                taskId =
                    if (kind ==
                        EventKind.BLOCK
                    ) {
                        it.taskId
                    } else {
                        null
                    },
                goalId = if (kind == EventKind.BLOCK) it.goalId else null,
            )
        }

    fun setPresence(presence: Presence) = update { it.copy(presence = presence) }

    /** A block takes the task's title when it has none yet. */
    fun setTask(
        task: TaskTarget?,
    ) = update { it.copy(taskId = task?.id, title = it.title.ifBlank { task?.title.orEmpty() }) }

    /** [scope] matters only for an occurrence of a series. */
    fun save(scope: EditScope, onSaved: (String) -> Unit) {
        val current = mutableDraft.value ?: return
        viewModelScope.launch {
            val outcome =
                when {
                    isNew -> {
                        events.save(current)
                    }

                    isRecurring && occurrenceDay != null -> {
                        events.saveOccurrence(
                            eventId,
                            occurrenceDay,
                            current,
                            scope,
                        )
                    }

                    else -> {
                        events.save(current.copy(id = eventId))
                    }
                }
            when (outcome) {
                is Outcome.Success -> {
                    val referenceId = if (isNew) outcome.value else eventId
                    when (
                        val linkOutcome =
                            projectLinks.setProject(
                                ProjectCalendarEventReference.internal(referenceId),
                                mutableProjectId.value,
                            )
                    ) {
                        is Outcome.Failure -> {
                            queue.reportFailure(linkOutcome)
                        }

                        is Outcome.Success -> {
                            // The id now holding the edit: a detached occurrence or a split series gets the reminders.
                            val timed = !current.allDay
                            val target = ReminderTarget(ReminderTargetType.EVENT, outcome.value)
                            queue.reportFailure(
                                reminderRepository.replace(target, reminders.value.map { it.fitTo(timed) }),
                            )
                            onSaved(outcome.value)
                        }
                    }
                }

                is Outcome.Failure -> {
                    report(outcome)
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
            queue.send(
                UserMessage(Res.string.event_deleted) {
                    // Back as it was: undeleted, with its previous dates and exceptions.
                    viewModelScope.launch {
                        val restored = events.restore(eventId)
                        queue.reportFailure(if (restored is Outcome.Success) events.save(before) else restored)
                    }
                },
            )
            onDeleted()
        }
    }

    /** A Planner block for a goal: its time goes into the activity log and counts for the goal, once per occurrence. */
    fun markGoalBlockDone() {
        if (isNew || series?.goalId == null) return
        val day = occurrenceDay ?: series?.startDate ?: return
        viewModelScope.launch {
            val outcome = events.logGoalBlock(eventId, day)
            if (outcome is Outcome.Failure) return@launch queue.reportFailure(outcome)
            queue.send(UserMessage(Res.string.event_goal_logged))
        }
    }

    private fun report(outcome: Outcome.Failure) {
        val error = outcome.error as? AppError.Validation ?: return queue.reportFailure(outcome)
        val text =
            when (error.field) {
                "title" -> Res.string.error_title
                "days" -> Res.string.error_days
                "until" -> Res.string.error_until
                "interval" -> Res.string.error_interval
                else -> Res.string.error_end
            }
        queue.send(UserMessage(text))
    }
}
