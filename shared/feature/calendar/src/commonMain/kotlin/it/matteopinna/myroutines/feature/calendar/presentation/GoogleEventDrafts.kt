package it.matteopinna.myroutines.feature.calendar.presentation

import it.matteopinna.myroutines.core.error.AppError
import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.core.time.today
import it.matteopinna.myroutines.designsystem.component.MessageQueue
import it.matteopinna.myroutines.designsystem.component.UserMessage
import it.matteopinna.myroutines.feature.calendar.domain.CalendarEvent
import it.matteopinna.myroutines.feature.calendar.resources.Res
import it.matteopinna.myroutines.feature.calendar.resources.error_end
import it.matteopinna.myroutines.feature.calendar.resources.error_title
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Duration.Companion.hours

private const val DEFAULT_START_HOUR = 9

/** An empty event starting at [start], or today at nine, lasting an hour. */
internal fun newGoogleDraft(
    start: LocalDateTime?,
    today: LocalDate,
    zone: TimeZone,
    until: LocalDateTime? = null,
): CalendarEvent {
    val begin = start ?: LocalDateTime(today, LocalTime(DEFAULT_START_HOUR, 0))
    val end = until ?: begin.toInstant(zone).plus(1.hours).toLocalDateTime(zone)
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

internal fun MessageQueue.reportGoogleFailure(outcome: Outcome.Failure) {
    val error = outcome.error as? AppError.Validation ?: return reportFailure(outcome)
    send(UserMessage(if (error.field == "title") Res.string.error_title else Res.string.error_end))
}
