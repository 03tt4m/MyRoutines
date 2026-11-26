package it.matteopinna.myroutines.feature.calendar.data

import it.matteopinna.myroutines.feature.calendar.domain.EventRepository
import it.matteopinna.myroutines.notifications.domain.AnchorOccurrence
import it.matteopinna.myroutines.notifications.domain.ReminderAnchor
import it.matteopinna.myroutines.notifications.domain.ReminderSource
import it.matteopinna.myroutines.notifications.domain.ReminderTargetType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.datetime.LocalDate
import kotlin.time.Clock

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
                        )
                    }
            }

    private companion object {
        const val SECONDS_PER_DAY = 86_400L
    }
}
