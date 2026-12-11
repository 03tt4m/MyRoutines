package it.matteopinna.myroutines.feature.calendar.data

import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.core.time.ZoneProvider
import it.matteopinna.myroutines.database.PlaceRepository
import it.matteopinna.myroutines.database.TravelBook
import it.matteopinna.myroutines.feature.calendar.domain.EventRepository
import it.matteopinna.myroutines.feature.calendar.domain.planner.tripEvent
import kotlinx.coroutines.flow.first

/** Writes the trip of a task the user confirms, and takes it away when the task leaves that time. */
class AutoTrips internal constructor(
    private val events: EventRepository,
    private val places: PlaceRepository,
    private val book: TravelBook,
    private val inserted: InsertedTrips,
    private val zones: ZoneProvider,
) {
    internal suspend fun insert(confirmation: Confirmation): Outcome<Unit> {
        val known = places.observeAllPlaces().first()
        val titles = known.associate { it.id to it.title }
        val written = mutableListOf<InsertedTrip>()
        var result: Outcome<Unit> = Outcome.Success(Unit)
        confirmedLegs(confirmation, known, book::minutes).forEach { (taskId, leg) ->
            val event = tripEvent(leg, titles, confirmation.day, zones.current()) ?: return@forEach
            when (val saved = events.save(event)) {
                is Outcome.Success -> {
                    written += InsertedTrip(confirmation.day, taskId, leg.arriveMinute, leg.toId, saved.value)
                }

                is Outcome.Failure -> {
                    result = saved
                }
            }
        }
        inserted.add(written)
        return result
    }

    /** Deletes the trips written for [taskIds] and still there; returns the ids of the deleted events. */
    internal suspend fun remove(taskIds: Set<String>): Set<String> =
        inserted
            .take(taskIds)
            .filter { trip -> events.observeBetween(trip.day, trip.day).first().any { it.id == trip.eventId } }
            .filter { events.delete(it.eventId) is Outcome.Success }
            .mapTo(mutableSetOf()) { it.eventId }
}
