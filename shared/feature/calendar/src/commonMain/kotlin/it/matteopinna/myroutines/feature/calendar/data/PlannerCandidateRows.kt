package it.matteopinna.myroutines.feature.calendar.data

import it.matteopinna.myroutines.core.work.Energy
import it.matteopinna.myroutines.core.work.TimeLeft
import it.matteopinna.myroutines.core.work.WorkContext
import it.matteopinna.myroutines.database.Movement
import it.matteopinna.myroutines.database.Place
import it.matteopinna.myroutines.database.SelectPlannable
import it.matteopinna.myroutines.feature.calendar.domain.planner.Candidate
import it.matteopinna.myroutines.feature.calendar.domain.planner.NEARBY_RADIUS_MINUTES
import it.matteopinna.myroutines.feature.calendar.domain.planner.PlaceSpot
import it.matteopinna.myroutines.feature.calendar.domain.planner.PlanTier
import kotlinx.datetime.LocalDate

private const val MILLIS_PER_MINUTE = 60_000L

/** The saved places and the trips already known between them (no network here). */
internal class KnownPlaces(
    places: List<Place>,
    private val movements: List<Movement>,
) {
    private val byId = places.associateBy { it.id }

    fun of(id: String?): Place? = id?.let(byId::get)

    /** Where something at [id] can be done from: there, then the places close by. */
    fun spots(id: String?): List<PlaceSpot> =
        listOfNotNull(of(id)?.let { PlaceSpot(it.title, it.address) }) + near(id)

    /** The places a short trip from [id], either way, nearest first. */
    fun near(id: String?): List<PlaceSpot> =
        movements
            .filter { it.deleted_at == null && it.duration_minutes <= NEARBY_RADIUS_MINUTES }
            .mapNotNull { move ->
                val other =
                    when (id) {
                        move.from_place_id -> move.to_place_id
                        move.to_place_id -> move.from_place_id
                        else -> return@mapNotNull null
                    }
                of(other)?.let { PlaceSpot(it.title, it.address, move.duration_minutes.toInt()) }
            }.sortedBy { it.minutes }
}

/** A plannable task of the shared schema as the Planner sees it; [places] says where it can be done. */
internal fun SelectPlannable.toCandidate(places: KnownPlaces): Candidate =
    Candidate(
        id = id,
        title = title,
        priority = priority.toInt(),
        asap = asap != 0L,
        dueDate = due_date?.let(LocalDate::parse),
        hardDeadline = hard_deadline != 0L,
        dueMinute = due_minute?.toInt(),
        plannedDate = planned_date?.let(LocalDate::parse),
        estimateMinutes = estimate_minutes?.toInt(),
        tier = PlanTier.fromStorage(tier),
        inProgress = state == "IN_PROGRESS",
        context = WorkContext.fromStorage(context),
        energy = Energy.fromStorage(energy),
        startDate = start_date?.let(LocalDate::parse),
        preferredDate = preferred_date?.let(LocalDate::parse),
        estimateMinMinutes = estimate_min_minutes?.toInt(),
        estimateMaxMinutes = estimate_max_minutes?.toInt(),
        opportunistic = opportunistic != 0L,
        earliestDate = earliest_date?.let(LocalDate::parse),
        placeId = place_id,
        placeTitle = places.of(place_id)?.title,
        placeAddress = places.of(place_id)?.address.orEmpty(),
        nearbyPlaces = places.near(place_id),
        canAnticipate = can_anticipate != 0L,
        unblocks = unblocks.toInt(),
        timeLeft =
            TimeLeft(
                trackedMinutes = (tracked_ms / MILLIS_PER_MINUTE).toInt(),
                writtenMinutes = remaining_minutes?.toInt(),
                writtenAtTracked = remaining_baseline_minutes?.toInt(),
            ),
    )
