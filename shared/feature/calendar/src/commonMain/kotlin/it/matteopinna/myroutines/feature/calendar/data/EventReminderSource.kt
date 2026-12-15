package it.matteopinna.myroutines.feature.calendar.data

import it.matteopinna.myroutines.feature.calendar.domain.CalendarEvent
import it.matteopinna.myroutines.feature.calendar.domain.EventRepository
import it.matteopinna.myroutines.notifications.domain.AnchorOccurrence
import it.matteopinna.myroutines.notifications.domain.ReminderAnchor
import it.matteopinna.myroutines.notifications.domain.ReminderSource
import it.matteopinna.myroutines.notifications.domain.ReminderTargetType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.daysUntil
import kotlinx.datetime.plus
import kotlinx.datetime.toInstant
import kotlin.time.Clock
import kotlin.time.Instant

/** Starts of events and of every occurrence of a series, in the event's own time zone. */
internal class EventReminderSource(
    private val events: EventRepository,
    private val clock: Clock,
) : ReminderSource {
    override val type = ReminderTargetType.EVENT

    override fun observeChanges(): Flow<Unit> {
        val day = LocalDate.fromEpochDays((clock.now().epochSeconds / SECONDS_PER_DAY).toInt())
        // Any change to the table reaches every query on it, whatever the range.
        return events.observeBetween(day, day).map { }
    }

    override suspend fun occurrences(ids: Set<String>, from: LocalDate, to: LocalDate): List<AnchorOccurrence> =
        events
            .observeBetween(from, to)
            .first()
            .filter { it.id in ids }
            .flatMap { event ->
                event
                    .occurrenceStarts(from, to)
                    .filter { it >= from }
                    .map { day ->
                        AnchorOccurrence(
                            event.id,
                            ReminderAnchor.START,
                            day,
                            event.startTime,
                            event.timeZone,
                            event.title,
                            endsAt = event.endOfOccurrence(day),
                        )
                    }
            }

    private companion object {
        const val SECONDS_PER_DAY = 86_400L
    }
}

private const val LAST_HOUR = 23
private const val LAST_MINUTE = 59

/** When the occurrence that starts on [day] is over: its end time, or the end of its last day. */
internal fun CalendarEvent.endOfOccurrence(day: LocalDate): Instant {
    val lastDay = day.plus(startDate.daysUntil(endDate), DateTimeUnit.DAY)
    val time = endTime ?: LocalTime(LAST_HOUR, LAST_MINUTE)
    return LocalDateTime(lastDay, time).toInstant(timeZone)
}
