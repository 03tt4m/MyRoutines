package it.matteopinna.myroutines.feature.calendar.presentation

import it.matteopinna.myroutines.core.error.AppError
import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.core.project.ProjectCalendarEventReference
import it.matteopinna.myroutines.core.project.ProjectCalendarLinkRepository
import it.matteopinna.myroutines.designsystem.component.MessageQueue
import it.matteopinna.myroutines.designsystem.component.UserMessage
import it.matteopinna.myroutines.feature.calendar.domain.CalendarEvent
import it.matteopinna.myroutines.feature.calendar.domain.EditScope
import it.matteopinna.myroutines.feature.calendar.domain.EventRepository
import it.matteopinna.myroutines.feature.calendar.resources.Res
import it.matteopinna.myroutines.feature.calendar.resources.error_days
import it.matteopinna.myroutines.feature.calendar.resources.error_end
import it.matteopinna.myroutines.feature.calendar.resources.error_interval
import it.matteopinna.myroutines.feature.calendar.resources.error_title
import it.matteopinna.myroutines.feature.calendar.resources.error_until
import it.matteopinna.myroutines.feature.calendar.resources.event_deleted
import it.matteopinna.myroutines.feature.calendar.resources.event_goal_logged
import it.matteopinna.myroutines.feature.calendar.resources.event_moved_with_trip
import it.matteopinna.myroutines.feature.calendar.resources.quick_saved
import it.matteopinna.myroutines.notifications.domain.ReminderRepository
import it.matteopinna.myroutines.notifications.domain.ReminderSpec
import it.matteopinna.myroutines.notifications.domain.ReminderTarget
import it.matteopinna.myroutines.notifications.domain.ReminderTargetType
import it.matteopinna.myroutines.notifications.domain.fitTo
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate

/** Saves and deletes the edited event, with its project and reminders, and says what went wrong. */
internal class EventEditorWrites(
    private val events: EventRepository,
    private val projectLinks: ProjectCalendarLinkRepository,
    private val reminders: ReminderRepository,
    private val queue: MessageQueue,
    private val trips: TripFollower = TripFollower(events),
) {
    /** Saves [draft] as a new event, as one occurrence of a series or over the stored one. */
    suspend fun persist(
        draft: CalendarEvent,
        eventId: String,
        recurring: Boolean,
        occurrence: LocalDate?,
        scope: EditScope,
    ): Outcome<String> =
        when {
            eventId.isBlank() -> events.save(draft)
            recurring && occurrence != null -> events.saveOccurrence(eventId, occurrence, draft, scope)
            else -> saveWithTrips(draft.copy(id = eventId))
        }

    /** A single event moved in the editor takes its trips along, and says so. */
    private suspend fun saveWithTrips(after: CalendarEvent): Outcome<String> {
        val before = events.observe(after.id).first()
        val saved = events.save(after)
        if (saved is Outcome.Success && before != null && trips.follow(before, after) != null) {
            queue.send(UserMessage(Res.string.event_moved_with_trip))
        }
        return saved
    }

    /** Links the saved event [referenceId] to its project, then stores the reminders on [savedId]. */
    suspend fun attach(
        referenceId: String,
        savedId: String,
        projectId: String?,
        specs: List<ReminderSpec>,
        timed: Boolean,
    ): Boolean {
        val linked = projectLinks.setProject(ProjectCalendarEventReference.internal(referenceId), projectId)
        if (linked is Outcome.Failure) {
            queue.reportFailure(linked)
            return false
        }
        val target = ReminderTarget(ReminderTargetType.EVENT, savedId)
        queue.reportFailure(reminders.replace(target, specs.map { it.fitTo(timed) }))
        return true
    }

    /** Offers to undo the deletion of [before]. */
    fun announceDeleted(eventId: String, before: CalendarEvent, scope: CoroutineScope) {
        queue.send(
            UserMessage(Res.string.event_deleted) {
                // Back as it was: undeleted, with its previous dates and exceptions.
                scope.launch {
                    val restored = events.restore(eventId)
                    queue.reportFailure(if (restored is Outcome.Success) events.save(before) else restored)
                }
            },
        )
    }

    /** Offers to undo a change to a series of the app: the series back as it was, without what the change added. */
    fun announceSaved(master: CalendarEvent, added: String, scope: CoroutineScope) {
        queue.send(
            UserMessage(Res.string.quick_saved) {
                scope.launch { queue.reportFailure(events.takeBackSeries(master, added)) }
            },
        )
    }

    fun report(outcome: Outcome.Failure) {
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

    suspend fun logGoalBlock(eventId: String, day: LocalDate) {
        val outcome = events.logGoalBlock(eventId, day)
        if (outcome is Outcome.Failure) return queue.reportFailure(outcome)
        queue.send(UserMessage(Res.string.event_goal_logged))
    }
}

/** The series as [master] was, without the occurrence or the split [added] that a change made beside it. */
internal suspend fun EventRepository.takeBackSeries(master: CalendarEvent, added: String?): Outcome<*> {
    val restored = save(master)
    return if (restored is Outcome.Success && added != null && added != master.id) delete(added) else restored
}
