package it.matteopinna.myroutines.feature.calendar.presentation.quick

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.core.task.TaskSeries
import it.matteopinna.myroutines.core.time.ZoneProvider
import it.matteopinna.myroutines.core.time.minuteOfDay
import it.matteopinna.myroutines.designsystem.component.MessageQueue
import it.matteopinna.myroutines.designsystem.component.UserMessage
import it.matteopinna.myroutines.feature.calendar.data.DefaultCalendarSettings
import it.matteopinna.myroutines.feature.calendar.domain.EventOrigin
import it.matteopinna.myroutines.feature.calendar.domain.EventRepository
import it.matteopinna.myroutines.feature.calendar.domain.GoogleEventRepository
import it.matteopinna.myroutines.feature.calendar.domain.QuickTasks
import it.matteopinna.myroutines.feature.calendar.domain.TaskShape
import it.matteopinna.myroutines.feature.calendar.domain.onOccurrence
import it.matteopinna.myroutines.feature.calendar.presentation.SeriesChanges
import it.matteopinna.myroutines.feature.calendar.presentation.TripFollower
import it.matteopinna.myroutines.feature.calendar.presentation.slot
import it.matteopinna.myroutines.feature.calendar.resources.Res
import it.matteopinna.myroutines.feature.calendar.resources.event_moved_with_trip
import it.matteopinna.myroutines.feature.calendar.resources.quick_saved
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

internal class QuickViewModel(
    private val events: EventRepository,
    private val google: GoogleEventRepository,
    private val tasks: QuickTasks,
    private val zones: ZoneProvider,
    private val defaults: DefaultCalendarSettings,
    taskSeries: TaskSeries? = null,
) : ViewModel() {
    val zone get() = zones.current()
    private val queue = MessageQueue()
    val messages = queue.messages
    val series = SeriesChanges(events, google, tasks, taskSeries, queue, viewModelScope)
    val writableCalendars = google.observeWritableCalendars()
    private val trips = TripFollower(events)

    /**
     * The values to put on the card, or null when this needs the full page: guests, a proposal of the Planner,
     * another time zone.
     */
    suspend fun load(target: QuickTarget): QuickDraft? =
        when (target) {
            is QuickTarget.New -> fresh(target)
            is QuickTarget.Event -> loadEvent(target)
            is QuickTarget.Google -> loadGoogle(target.id)
            is QuickTarget.Task -> loadTask(target.id)
        }

    private suspend fun fresh(target: QuickTarget.New): QuickDraft =
        QuickDraft(
            type = QuickType.TASK,
            title = "",
            day = target.start.date,
            minute = target.start.time.minuteOfDay(),
            minutes = target.minutes,
            calendarId = defaults.observe().first().calendarId(writableCalendars.first()),
        )

    private suspend fun loadEvent(target: QuickTarget.Event): QuickDraft? =
        events
            .observe(target.id)
            .first()
            ?.takeUnless { it.timeZone != zones.current() }
            ?.takeUnless { it.taskId != null && it.origin == EventOrigin.PLANNER }
            ?.let { if (it.recurrence.repeats) it.onOccurrence(target.occurrence) else it }
            ?.toDraft(null)

    private suspend fun loadGoogle(id: String): QuickDraft? =
        google
            .observe(id)
            .first()
            ?.takeIf { it.editable && !it.masked && it.guests == 0 }
            ?.takeIf { it.event.timeZone == zones.current() }
            ?.let { it.event.toDraft(it.calendar.id).copy(movable = !it.occurrence) }

    private suspend fun loadTask(id: String): QuickDraft? {
        val shape = tasks.load(id) ?: return null
        return QuickDraft(
            type = QuickType.TASK,
            title = shape.title,
            day = shape.day,
            minute = shape.minute,
            minutes = shape.minutes,
            kind = shape.kind,
            place = shape.place,
        )
    }

    /** Writes the card; [onCreated] receives the id of a new task. */
    fun save(target: QuickTarget, draft: QuickDraft, onCreated: (String) -> Unit = {}) {
        viewModelScope.launch {
            when (target) {
                is QuickTarget.New -> create(draft, onCreated)
                is QuickTarget.Event -> saveEvent(target, draft)
                is QuickTarget.Google -> saveGoogle(target.id, draft)
                is QuickTarget.Task -> saveTask(target.id, draft)
            }
        }
    }

    private suspend fun create(draft: QuickDraft, onCreated: (String) -> Unit) {
        if (draft.type == QuickType.TASK) {
            when (val outcome = tasks.create(draft.toShape())) {
                is Outcome.Success -> onCreated(outcome.value)
                is Outcome.Failure -> queue.reportFailure(outcome)
            }
            return
        }
        val event = draft.toEvent(zones.current())
        val calendar = draft.calendarId.takeIf { draft.type == QuickType.EVENT }
        val outcome =
            if (calendar == null) events.save(event.copy(labelId = null)) else google.create(calendar, event)
        queue.reportFailure(outcome)
    }

    private suspend fun saveEvent(target: QuickTarget.Event, draft: QuickDraft) {
        val before = events.observe(target.id).first() ?: return
        if (before.recurrence.repeats) return series.event(before, target.occurrence) { it.changedTo(draft) }
        val after = before.changedTo(draft)
        done(events.save(after), { trips.follow(before, after) }) { events.save(before) }
    }

    private suspend fun saveGoogle(id: String, draft: QuickDraft) {
        val before = google.observe(id).first() ?: return
        // Google cannot move one occurrence to another calendar: the card does not offer it.
        if (before.occurrence) return series.google(id, before, before.event.changedTo(draft))
        val moved = draft.calendarId?.takeIf { it != before.calendar.id }
        // Moving back is not offered: the undo restores the values in the calendar the event is now in.
        val after = before.event.changedTo(draft)
        done(google.update(id, after, moved), { trips.follow(before.event, after) }) { google.update(id, before.event) }
    }

    private suspend fun saveTask(id: String, draft: QuickDraft) {
        val before = tasks.load(id) ?: return
        if (series.task(id, draft.toShape())) return
        val after = draft.toShape()
        val follow = suspend { trips.follow(before.place, before.slot(), after.slot()) }
        done(tasks.save(id, after), follow) { tasks.save(id, before) }
    }

    /** Says it is saved, moving the trips to and from it along ([follow]); "Annulla" puts both back. */
    private suspend fun <T> done(
        outcome: Outcome<T>,
        follow: suspend () -> (suspend () -> Unit)? = { null },
        undo: suspend () -> Outcome<*>,
    ) {
        if (outcome !is Outcome.Success) return queue.reportFailure(outcome)
        val undoTrips = follow()
        val text = if (undoTrips == null) Res.string.quick_saved else Res.string.event_moved_with_trip
        queue.send(
            UserMessage(text, undo = {
                viewModelScope.launch {
                    queue.reportFailure(undo())
                    undoTrips?.invoke()
                }
            }),
        )
    }

    /** The task loses its day and time: it goes back among the tasks that are not scheduled. */
    fun unschedule(id: String) {
        viewModelScope.launch { loadTask(id)?.let { saveTask(id, it.copy(day = null, minute = null)) } }
    }

    private fun QuickDraft.toShape(): TaskShape =
        TaskShape(title.trim(), day, minute.takeIf { day != null }, kind, minutes, place)
}
