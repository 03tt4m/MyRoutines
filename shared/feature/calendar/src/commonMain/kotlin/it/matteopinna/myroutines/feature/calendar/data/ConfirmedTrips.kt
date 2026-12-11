package it.matteopinna.myroutines.feature.calendar.data

import it.matteopinna.myroutines.database.Place
import it.matteopinna.myroutines.feature.calendar.domain.CalendarItem
import it.matteopinna.myroutines.feature.calendar.domain.ItemRef
import it.matteopinna.myroutines.feature.calendar.domain.ItemType
import it.matteopinna.myroutines.feature.calendar.domain.Presence
import it.matteopinna.myroutines.feature.calendar.domain.planner.TravelLeg
import it.matteopinna.myroutines.feature.calendar.domain.planner.TravelStop
import it.matteopinna.myroutines.feature.calendar.domain.planner.travelLegs
import it.matteopinna.myroutines.feature.calendar.domain.planner.withMargin
import kotlinx.datetime.LocalDate

/** A task the user just gave a time to, and where it is done. */
internal data class ConfirmedTask(
    val minute: Int,
    val place: String,
)

/** The day as the user saw it when confirming. */
internal data class Confirmation(
    val day: LocalDate,
    val timeline: List<CalendarItem>,
    /** By task id. */
    val tasks: Map<String, ConfirmedTask>,
    val startPlaceId: String?,
    /** Rest and kept-free times: no trip is written over them. */
    val kept: List<IntRange> = emptyList(),
    val nowMinute: Int = 0,
)

/** A trip to write for a confirmed task. */
internal data class ConfirmedLeg(
    val taskId: String,
    val leg: TravelLeg,
)

/** The task an item of the day is, or is time for. */
internal val CalendarItem.ownTask: String? get() = (ref as? ItemRef.Task)?.id ?: taskId

/**
 * The trips the confirmed tasks need: one for each that is somewhere else than what comes before, unless a
 * trip already arrives then, the time is not known or the trip would fall on something else.
 */
internal suspend fun confirmedLegs(
    confirmation: Confirmation,
    places: List<Place>,
    minutes: suspend (from: Place, to: Place) -> Int?,
): List<ConfirmedLeg> {
    val day = confirmation.day
    val tasks = confirmation.tasks
    val (own, others) =
        confirmation.timeline
            .filter { !it.allDay && it.start.date == day }
            .partition { it.ownTask in tasks }
    // What is only proposed is not somewhere the user goes yet.
    val fixed = others.filterNot { it.proposed }
    val confirmed =
        tasks.mapNotNull { (id, task) -> places.named(task.place)?.let { id to TravelStop(task.minute, it.id) } }
    val stops =
        fixed
            .filter { it.type != ItemType.TRAVEL && it.location.isNotBlank() && it.presence != Presence.ABSENT }
            .mapNotNull { item -> places.named(item.location)?.let { TravelStop(item.minutesOn(day).first, it.id) } }
    val arrivals = fixed.filter { it.type == ItemType.TRAVEL }.mapTo(mutableSetOf()) { it.minutesOn(day).last }
    // The confirmed blocks that stay where they were proposed take their time too.
    val staying = own.filter { it.minutesOn(day).first == tasks[it.ownTask]?.minute }
    val taken = confirmation.kept + (fixed.filter { it.takesPlanTime } + staying).map { it.minutesOn(day) }
    val start = PlannerTrips(places).startOf(confirmation.startPlaceId)
    val byId = places.associateBy { it.id }
    return travelLegs(start, stops + confirmed.map { it.second }, arrivals) { _, _ -> null }
        .filter { it.arriveMinute > confirmation.nowMinute }
        .mapNotNull { leg ->
            val task =
                confirmed.firstOrNull { (_, stop) ->
                    stop.startMinute == leg.arriveMinute && stop.placeId == leg.toId
                } ?: return@mapNotNull null
            val from = byId[leg.fromId] ?: return@mapNotNull null
            val to = byId[leg.toId] ?: return@mapNotNull null
            val known = minutes(from, to) ?: return@mapNotNull null
            ConfirmedLeg(task.first, leg.copy(minutes = withMargin(known)))
        }.filter { confirmedLeg ->
            val depart = confirmedLeg.leg.departMinute ?: return@filter false
            taken.none { depart < it.last && confirmedLeg.leg.arriveMinute > it.first }
        }
}
