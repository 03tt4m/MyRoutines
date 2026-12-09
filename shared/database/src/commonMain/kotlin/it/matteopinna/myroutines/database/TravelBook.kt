package it.matteopinna.myroutines.database

import it.matteopinna.myroutines.core.travel.TravelMode
import it.matteopinna.myroutines.core.travel.TravelResult
import it.matteopinna.myroutines.core.travel.TravelTimes
import kotlinx.coroutines.flow.first

/**
 * The travel times between places, worked out on their own from the addresses and kept as movements.
 * Calendar events keep their own times, so a new address never rewrites the past.
 */
class TravelBook(
    private val places: PlaceRepository,
    private val times: TravelTimes?,
) {
    /** Minutes from one place to the other; null when they cannot be known (no address, key or network). */
    suspend fun minutes(from: Place, to: Place): Int? {
        val known = places.observeMovements(from.id, to.id).first().firstOrNull()
        return known?.duration_minutes?.toInt() ?: compute(from, to)
    }

    /** How the known trip between two places is made, if there is one. */
    suspend fun modeOf(from: Place, to: Place): TravelMode? =
        places
            .observeMovements(from.id, to.id)
            .first()
            .firstOrNull()
            ?.let { TravelMode.fromStorage(it.mode) }

    /** Works the trip out again in another [mode] and keeps it as the one for this route. */
    suspend fun switchMode(from: Place, to: Place, mode: TravelMode): Int? = compute(from, to, mode)

    /** After an address changes: the old times of this place go and are asked again. */
    suspend fun refresh(placeId: String) {
        val all = places.observeAllPlaces().first()
        val changed = all.firstOrNull { it.id == placeId } ?: return
        val moves =
            places.observeMovements().first().filter {
                it.from_place_id == placeId || it.to_place_id == placeId
            }
        val byId = all.associateBy { it.id }
        // Trips worked out are asked again, in the same way; those typed by hand are the user's and stay.
        moves.forEach { move ->
            val mode = TravelMode.fromStorage(move.mode)
            val from = byId[move.from_place_id]
            val to = byId[move.to_place_id]
            if (mode.calculated && from != null && to != null) compute(from, to, mode)
        }
        all.filter { it.id != placeId }.forEach { other ->
            if (moves.none { it.from_place_id == placeId && it.to_place_id == other.id }) compute(changed, other)
            if (moves.none { it.from_place_id == other.id && it.to_place_id == placeId }) compute(other, changed)
        }
    }

    private suspend fun compute(from: Place, to: Place, mode: TravelMode = TravelMode.CAR): Int? {
        val service = times?.takeIf { it.hasKey() } ?: return null
        if (from.address.isBlank() || to.address.isBlank()) return null
        val found = service.between(from.address, to.address, mode) as? TravelResult.Found ?: return null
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
