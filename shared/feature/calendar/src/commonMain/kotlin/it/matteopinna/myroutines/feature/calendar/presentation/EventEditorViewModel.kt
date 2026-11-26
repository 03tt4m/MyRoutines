package it.matteopinna.myroutines.feature.calendar.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import it.matteopinna.myroutines.core.error.AppError
import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.core.time.today
import it.matteopinna.myroutines.designsystem.component.MessageQueue
import it.matteopinna.myroutines.designsystem.component.UserMessage
import it.matteopinna.myroutines.feature.calendar.domain.CalendarEvent
import it.matteopinna.myroutines.feature.calendar.domain.EditScope
import it.matteopinna.myroutines.feature.calendar.domain.EventKind
import it.matteopinna.myroutines.feature.calendar.domain.EventRepository
import it.matteopinna.myroutines.feature.calendar.domain.Frequency
import it.matteopinna.myroutines.feature.calendar.domain.TaskTarget
import it.matteopinna.myroutines.feature.calendar.domain.TaskTargets
import it.matteopinna.myroutines.feature.calendar.domain.toItems
import it.matteopinna.myroutines.feature.calendar.resources.Res
import it.matteopinna.myroutines.feature.calendar.resources.error_days
import it.matteopinna.myroutines.feature.calendar.resources.error_end
import it.matteopinna.myroutines.feature.calendar.resources.error_interval
import it.matteopinna.myroutines.feature.calendar.resources.error_title
import it.matteopinna.myroutines.feature.calendar.resources.error_until
import it.matteopinna.myroutines.feature.calendar.resources.event_deleted
import it.matteopinna.myroutines.notifications.data.ReminderSettings
import it.matteopinna.myroutines.notifications.domain.ReminderAnchor
import it.matteopinna.myroutines.notifications.domain.ReminderRepository
import it.matteopinna.myroutines.notifications.domain.ReminderSpec
import it.matteopinna.myroutines.notifications.domain.ReminderTarget
import it.matteopinna.myroutines.notifications.domain.ReminderTargetType
import it.matteopinna.myroutines.notifications.domain.fitTo
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock
import kotlin.time.Duration.Companion.hours

private const val STOP_TIMEOUT_MS = 5_000L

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
    clock: Clock,
    private val reminderRepository: ReminderRepository,
    reminderSettings: ReminderSettings,
) : ViewModel() {
    private val queue = MessageQueue()
    val messages = queue.messages
    val today: LocalDate = clock.today()
    val isNew: Boolean = eventId.isBlank()
    private val occurrenceDay: LocalDate? = occurrence.takeIf { it.isNotBlank() }?.let(LocalDate::parse)

    /** The stored series, kept to undo a delete and to know whether to ask which occurrences change. */
    private var series: CalendarEvent? = null
    private val mutableDraft = MutableStateFlow<CalendarEvent?>(null)
    val draft: StateFlow<CalendarEvent?> = mutableDraft

    val isRecurring: Boolean get() = series?.recurrence?.repeats == true

    /** Kept with the draft and saved with it: a new event has no id until "Salva". */
    private val mutableReminders = MutableStateFlow<List<ReminderSpec>>(emptyList())
    val reminders: StateFlow<List<ReminderSpec>> = mutableReminders

    val tasks: StateFlow<List<TaskTarget>> =
        targets.observeOpen().stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    /** Titles of the other events and blocks at the same time as the draft (spec §8 conflicts). */
    val overlaps: StateFlow<List<String>> =
        mutableDraft
            .filterNotNull()
            .map { it.copy(title = "x", recurrence = it.recurrence.copy(frequency = Frequency.NONE)) }
            .distinctUntilChanged()
            .flatMapLatest { probe ->
                if (probe.allDay) return@flatMapLatest flowOf(emptyList())
                val zone = TimeZone.currentSystemDefault()
                val mine =
                    probe.toItems(probe.startDate, probe.endDate, zone).firstOrNull()
                        ?: return@flatMapLatest flowOf(emptyList())
                events
                    .observeBetween(
                        probe.startDate.minus(1, DateTimeUnit.DAY),
                        probe.endDate.plus(1, DateTimeUnit.DAY),
                    ).map { list ->
                        list
                            .filter { it.id != eventId }
                            .flatMap { it.toItems(probe.startDate, probe.endDate, zone) }
                            .filter { !it.allDay && it.start < mine.end && it.end > mine.start }
                            .map { it.title }
                            .distinct()
                    }
            }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    init {
        viewModelScope.launch {
            mutableDraft.value =
                if (isNew) {
                    newEvent(newStart.takeIf { it.isNotBlank() }?.let(LocalDateTime::parse))
                } else {
                    val stored = events.observe(eventId).first()
                    series = stored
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
        val zone = TimeZone.currentSystemDefault()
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

    /** Shows a series at the tapped occurrence, keeping its length. */
    private fun CalendarEvent.atOccurrence(day: LocalDate?): CalendarEvent {
        if (day == null || day == startDate) return this
        return copy(startDate = day, endDate = day.plus(spanDays, DateTimeUnit.DAY))
    }

    fun update(transform: (CalendarEvent) -> CalendarEvent) = mutableDraft.update { it?.let(transform) }

    fun setReminders(specs: List<ReminderSpec>) {
        mutableReminders.value = specs
    }

    fun setAllDay(allDay: Boolean) =
        update {
            if (allDay) {
                it.copy(startTime = null, endTime = null)
            } else {
                it.copy(startTime = LocalTime(9, 0), endTime = LocalTime(10, 0), endDate = it.startDate)
            }
        }

    /** Moving the start keeps the length, as in every calendar. */
    fun setStart(date: LocalDate, time: LocalTime?) =
        update { event ->
            val startTime = event.startTime
            val endTime = event.endTime
            if (time == null || startTime == null || endTime == null) {
                event.copy(startDate = date, endDate = date.plus(event.spanDays, DateTimeUnit.DAY))
            } else {
                val zone = event.timeZone
                val length =
                    LocalDateTime(event.endDate, endTime).toInstant(zone) -
                        LocalDateTime(event.startDate, startTime).toInstant(zone)
                val end = LocalDateTime(date, time).toInstant(zone).plus(length).toLocalDateTime(zone)
                event.copy(startDate = date, startTime = time, endDate = end.date, endTime = end.time)
            }
        }

    fun setEnd(date: LocalDate, time: LocalTime?) = update { it.copy(endDate = date, endTime = time ?: it.endTime) }

    fun setFrequency(frequency: Frequency) =
        update {
            val days =
                if (frequency == Frequency.WEEKLY &&
                    it.recurrence.days.isEmpty()
                ) {
                    setOf(it.startDate.dayOfWeek)
                } else {
                    it.recurrence.days
                }
            it.copy(recurrence = it.recurrence.copy(frequency = frequency, days = days))
        }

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
            )
        }

    /** A block takes the task's title when it has none yet. */
    fun setTask(
        task: TaskTarget?,
    ) = update { it.copy(taskId = task?.id, title = it.title.ifBlank { task?.title.orEmpty() }) }

    /** [scope] matters only for an occurrence of a series. */
    fun save(scope: EditScope, onSaved: () -> Unit) {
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
                    // The id now holding the edit: a detached occurrence or a split series gets the reminders.
                    val timed = !current.allDay
                    val target = ReminderTarget(ReminderTargetType.EVENT, outcome.value)
                    queue.reportFailure(reminderRepository.replace(target, reminders.value.map { it.fitTo(timed) }))
                    onSaved()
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
