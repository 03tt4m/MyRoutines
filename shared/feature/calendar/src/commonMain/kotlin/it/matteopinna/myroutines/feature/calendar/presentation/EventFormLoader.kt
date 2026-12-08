package it.matteopinna.myroutines.feature.calendar.presentation

import it.matteopinna.myroutines.core.project.ProjectCalendarEventReference
import it.matteopinna.myroutines.core.project.ProjectCalendarLinkRepository
import it.matteopinna.myroutines.feature.calendar.domain.CalendarEvent
import it.matteopinna.myroutines.feature.calendar.domain.EventRepository
import it.matteopinna.myroutines.notifications.data.ReminderSettings
import it.matteopinna.myroutines.notifications.domain.ReminderAnchor
import it.matteopinna.myroutines.notifications.domain.ReminderRepository
import it.matteopinna.myroutines.notifications.domain.ReminderSpec
import it.matteopinna.myroutines.notifications.domain.ReminderTarget
import it.matteopinna.myroutines.notifications.domain.ReminderTargetType
import kotlinx.coroutines.flow.first
import kotlinx.datetime.LocalDate

/** What the event form holds, to know whether it changed. */
internal data class EventForm(
    val event: CalendarEvent,
    val reminders: List<ReminderSpec>,
    val projectId: String?,
)

/** The stored event, opened on one occurrence, or the starting point of a new one. */
internal class EventFormLoader(
    private val events: EventRepository,
    private val projectLinks: ProjectCalendarLinkRepository,
    private val reminders: ReminderRepository,
    private val reminderSettings: ReminderSettings,
    private val drafts: EventDrafts,
) {
    class Loaded(
        val series: CalendarEvent?,
        val event: CalendarEvent?,
        val reminders: List<ReminderSpec>,
        val projectId: String?,
    )

    suspend fun load(eventId: String, newStart: String, occurrence: LocalDate?, newProject: String?): Loaded {
        if (eventId.isBlank()) {
            val minutes = reminderSettings.current().eventDefaultMinutes
            val defaults = minutes?.let { listOf(ReminderSpec(ReminderAnchor.START, it)) }.orEmpty()
            return Loaded(null, drafts.new(newStart), defaults, newProject)
        }
        val stored = events.observe(eventId).first()
        return Loaded(
            series = stored,
            event = stored?.let { with(drafts) { it.atOccurrence(occurrence) } },
            reminders = reminders.observe(ReminderTarget(ReminderTargetType.EVENT, eventId)).first(),
            projectId =
                stored?.let {
                    projectLinks.observeProjectId(ProjectCalendarEventReference.internal(eventId)).first()
                },
        )
    }
}
