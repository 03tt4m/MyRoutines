package it.matteopinna.myroutines.feature.calendar.presentation

import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.designsystem.component.MessageQueue
import it.matteopinna.myroutines.designsystem.component.UserMessage
import it.matteopinna.myroutines.feature.calendar.domain.CalendarEvent
import it.matteopinna.myroutines.feature.calendar.domain.EditScope
import it.matteopinna.myroutines.feature.calendar.domain.GoogleEventRepository
import it.matteopinna.myroutines.feature.calendar.domain.Recurrence
import it.matteopinna.myroutines.feature.calendar.domain.asSeriesEdit
import it.matteopinna.myroutines.feature.calendar.resources.Res
import it.matteopinna.myroutines.feature.calendar.resources.quick_saved
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Saves a change to an existing event: to its series, whole or from this occurrence on, when [original], the
 * occurrence as it was, is given and [scope] asks for it; otherwise to this event alone, moved to [calendarId]
 * if it can move.
 */
internal suspend fun GoogleEventRepository.saveChange(
    eventId: String,
    edited: CalendarEvent,
    original: CalendarEvent?,
    scope: EditScope,
    calendarId: String?,
): Outcome<*> =
    if (original != null && scope != EditScope.THIS) {
        updateSeries(eventId, edited.asSeriesEdit(original), following = scope == EditScope.FOLLOWING)
    } else {
        update(eventId, edited.copy(recurrence = Recurrence.NONE), calendarId)
    }

/** Offers to take back a change to an occurrence of a Google series. */
internal fun MessageQueue.announceSaved(
    scope: CoroutineScope,
    repository: GoogleEventRepository,
    eventId: String,
    before: CalendarEvent,
    edited: CalendarEvent,
    reach: EditScope,
) {
    send(
        UserMessage(Res.string.quick_saved) {
            scope.launch {
                val back = repository.saveChange(eventId, before, edited, reach, calendarId = null)
                if (back is Outcome.Failure) reportGoogleFailure(back)
            }
        },
    )
}
