package it.matteopinna.myroutines.database

import it.matteopinna.myroutines.core.error.Outcome
import kotlinx.coroutines.flow.Flow

/** CRUD for places and movements (spec §3 punto 25).
 *  Uses the SQLDelight-generated row classes [Place] and [Movement] directly as domain models. */
interface PlaceRepository {
    fun observeAllPlaces(): Flow<List<Place>>

    fun observePlace(id: String): Flow<Place?>

    fun observeMovements(fromPlaceId: String? = null, toPlaceId: String? = null): Flow<List<Movement>>

    fun observeMovement(id: String): Flow<Movement?>

    suspend fun savePlace(place: Place): Outcome<String>

    suspend fun saveMovement(movement: Movement): Outcome<String>

    suspend fun deletePlace(id: String): Outcome<Unit>

    suspend fun deleteMovement(id: String): Outcome<Unit>
}
