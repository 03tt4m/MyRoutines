package it.matteopinna.myroutines.database

import it.matteopinna.myroutines.core.travel.TravelMode
import it.matteopinna.myroutines.core.travel.TravelResult
import it.matteopinna.myroutines.core.travel.TravelTimes
import kotlinx.coroutines.flow.first

/**
 * The travel times between places, kept as movements. A route is asked to the service only when something
 * needs it (two places one after the other in a day): the quota is small and most pairs are never made.
 * Calendar events keep their own times, so a new address never rewrites the past.
 */
class TravelBook(
    private val places: PlaceRepository,
    private val times: TravelTimes?,
) {
    /** Routes whose addresses the service did not understand: not asked again until an address changes. */
    private val notFound = mutableSetOf<Triple<String, String, TravelMode>>()

    /** Minutes from one place to the other; null when they cannot be known (no address, key or network). */
    suspend fun minutes(from: Place, to: Place): Int? = knownMinutes(from, to) ?: compute(from, to)

    /** The minutes already kept for this route, without asking the service. */
    suspend fun knownMinutes(from: Place, to: Place): Int? =
        places
            .observeMovements(from.id, to.id)
            .first()
            .firstOrNull()
            ?.duration_minutes
            ?.toInt()

    /** How the known trip between two places is made, if there is one. */
    suspend fun modeOf(from: Place, to: Place): TravelMode? =
        places
            .observeMovements(from.id, to.id)
            .first()
            .firstOrNull()
            ?.let { TravelMode.fromStorage(it.mode) }

    /** Works the trip out again in another [mode] and keeps it as the one for this route. */
    suspend fun switchMode(from: Place, to: Place, mode: TravelMode): Int? = compute(from, to, mode)

    /**
     * After an address changes. Car times of this place are dropped and asked again the next time the route
     * is needed. Bike and foot were chosen by the user, so they are asked again now to keep the choice.
     * Trips typed by hand stay.
     */
    suspend fun refresh(placeId: String) {
        val byId = places.observeAllPlaces().first().associateBy { it.id }
        if (byId[placeId]?.address.isNullOrBlank() || times?.hasKey() != true) return
        val moves =
            places.observeMovements().first().filter {
                it.from_place_id == placeId || it.to_place_id == placeId
            }
        moves.forEach { move ->
            val mode = TravelMode.fromStorage(move.mode)
            val from = byId[move.from_place_id]?.takeIf { it.address.isNotBlank() }
            val to = byId[move.to_place_id]?.takeIf { it.address.isNotBlank() }
            if (!mode.calculated || from == null || to == null) return@forEach
            if (mode == TravelMode.CAR || compute(from, to, mode) == null) places.deleteMovement(move.id)
        }
    }

    private suspend fun compute(from: Place, to: Place, mode: TravelMode = TravelMode.CAR): Int? {
        val service = times?.takeIf { it.hasKey() } ?: return null
        if (from.address.isBlank() || to.address.isBlank()) return null
        val route = Triple(from.address, to.address, mode)
        if (route in notFound) return null
        val result = service.between(from.address, to.address, mode)
        if (result == TravelResult.AddressNotFound) notFound += route
        val found = result as? TravelResult.Found ?: return null
        val minutes = found.minutes.coerceAtLeast(1)
        places.saveMovement(
            Movement(
                id = "",
                from_place_id = from.id,
                to_place_id = to.id,
                duration_minutes = minutes.toLong(),
                created_at = 0,
                updated_at = 0,
                deleted_at = null,
                version = 0,
                mode = mode.name,
            ),
        )
        return minutes
    }
}
