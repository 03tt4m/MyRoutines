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

    /** After an address changes: the old times of this place go and are asked again. */
    suspend fun refresh(placeId: String) {
        val all = places.observeAllPlaces().first()
        val changed = all.firstOrNull { it.id == placeId } ?: return
        places
            .observeMovements()
            .first()
            .filter { it.from_place_id == placeId || it.to_place_id == placeId }
            .forEach { places.deleteMovement(it.id) }
        all.filter { it.id != placeId }.forEach { other ->
            compute(changed, other)
            compute(other, changed)
        }
    }

    private suspend fun compute(from: Place, to: Place): Int? {
        val service = times?.takeIf { it.hasKey() } ?: return null
        if (from.address.isBlank() || to.address.isBlank()) return null
        val found = service.between(from.address, to.address, TravelMode.CAR) as? TravelResult.Found ?: return null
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
            ),
        )
        return minutes
    }
}
