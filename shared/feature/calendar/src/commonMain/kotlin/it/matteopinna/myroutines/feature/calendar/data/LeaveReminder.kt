package it.matteopinna.myroutines.feature.calendar.data

import it.matteopinna.myroutines.core.storage.KeyValueStore
import it.matteopinna.myroutines.core.time.ZoneProvider
import it.matteopinna.myroutines.database.PlaceRepository
import it.matteopinna.myroutines.feature.calendar.domain.CalendarFeed
import it.matteopinna.myroutines.feature.calendar.domain.CalendarItem
import it.matteopinna.myroutines.feature.calendar.domain.EventRepository
import it.matteopinna.myroutines.feature.calendar.domain.ItemRef
import it.matteopinna.myroutines.feature.calendar.domain.PlannerSource
import it.matteopinna.myroutines.feature.calendar.domain.planner.toTime
import it.matteopinna.myroutines.feature.calendar.domain.toItems
import it.matteopinna.myroutines.feature.calendar.resources.Res
import it.matteopinna.myroutines.feature.calendar.resources.leave_body
import it.matteopinna.myroutines.feature.calendar.resources.leave_title
import it.matteopinna.myroutines.notifications.data.NewNotification
import it.matteopinna.myroutines.notifications.domain.LinkTarget
import it.matteopinna.myroutines.notifications.domain.NotificationKind
import it.matteopinna.myroutines.notifications.engine.PassOutcome
import it.matteopinna.myroutines.notifications.engine.PassParticipant
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime
import org.jetbrains.compose.resources.getString
import kotlin.time.Clock
import kotlin.time.Instant

/** Title and text of the notification. */
internal typealias LeaveText = suspend (Departure) -> Pair<String, String>

private suspend fun leaveText(departure: Departure): Pair<String, String> =
    getString(Res.string.leave_title, departure.title) to
        getString(Res.string.leave_body, departure.place, departure.arriveMinute.toTime().toString())

/**
 * "È ora di partire": one notification when the trip to the next thing somewhere else has to start, in the
 * passes of the reminder engine (ADR 0023). On by default, per device.
 */
internal class LeaveReminder(
    private val events: EventRepository,
    private val feed: CalendarFeed,
    private val source: PlannerSource,
    private val places: PlaceRepository,
    private val settings: KeyValueStore,
    private val clock: Clock,
    private val zones: ZoneProvider,
    private val text: LeaveText = ::leaveText,
) : PassParticipant {
    private fun observeEnabled(): Flow<String?> = settings.observe(KEY)

    override fun observeChanges(): Flow<Unit> {
        val zone = zones.current()
        val today = clock.now().toLocalDateTime(zone).date
        val tomorrow = today.plus(1, DateTimeUnit.DAY)
        return combine(
            events.observeBetween(today, tomorrow),
            feed.observe(today, tomorrow, zone),
            places.observeAllPlaces(),
            places.observeMovements(),
            observeEnabled(),
        ) { _, _, _, _, _ -> }
    }

    override suspend fun pass(now: Instant): PassOutcome {
        if (!isEnabled(observeEnabled().first())) return PassOutcome()
        val zone = zones.current()
        val today = now.toLocalDateTime(zone).date
        val trips = PlannerTrips(places.observeAllPlaces().first(), places.observeMovements().first())
        val taskPlaces = trips.placesOf(source.observeScheduled().first())
        val due = mutableListOf<NewNotification>()
        val coming = mutableListOf<Instant>()
        // Tomorrow too: an early start can mean leaving soon after midnight.
        listOf(today, today.plus(1, DateTimeUnit.DAY)).forEach { day ->
            val items = itemsOn(day)
            val start = source.observeSituation(day).first().startPlaceId
            trips.departuresOf(day, items, start, taskPlaces).forEach { departure ->
                val leaveAt = at(day, departure.leaveMinute)
                if (leaveAt > now) {
                    coming += leaveAt
                } else if (now < at(day, departure.arriveMinute)) {
                    due += notification(day, departure, leaveAt, items.first { it.key == departure.key })
                }
            }
        }
        return PassOutcome(due, coming.minOrNull())
    }

    private suspend fun itemsOn(day: LocalDate): List<CalendarItem> {
        val zone = zones.current()
        val own =
            events
                .observeBetween(day.minus(1, DateTimeUnit.DAY), day.plus(1, DateTimeUnit.DAY))
                .first()
                .flatMap { it.toItems(day, day, zone) }
        return (own + feed.observe(day, day, zone).first()).filterNot { it.done }
    }

    private suspend fun notification(
        day: LocalDate,
        departure: Departure,
        leaveAt: Instant,
        item: CalendarItem,
    ): NewNotification {
        val (title, body) = text(departure)
        val event = (item.ref as? ItemRef.Event)?.id
        return NewNotification(
            kind = NotificationKind.REMINDER,
            title = title,
            body = body,
            dueAt = leaveAt,
            link = event?.let { LinkTarget.EVENT },
            targetId = event,
            silent = false,
            important = false,
            // Moving the thing to another time rings again; the same time never twice.
            occurrenceKey = "leave:${departure.key}:$day:${departure.arriveMinute}",
        )
    }

    private fun at(day: LocalDate, minute: Int): Instant =
        LocalDateTime(day, minute.toTime()).toInstant(zones.current())

    companion object {
        const val KEY = "planner.leave_reminder"

        fun isEnabled(stored: String?): Boolean = stored != "false"
    }
}
