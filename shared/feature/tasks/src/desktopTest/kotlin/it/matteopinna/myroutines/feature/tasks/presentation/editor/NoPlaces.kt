package it.matteopinna.myroutines.feature.tasks.presentation.editor

import it.matteopinna.myroutines.database.Movement
import it.matteopinna.myroutines.database.Place
import it.matteopinna.myroutines.database.PlaceRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

internal object NoPlaces : PlaceRepository {
    override fun observeAllPlaces(): Flow<List<Place>> = flowOf(emptyList())

    override fun observePlace(id: String): Flow<Place?> = flowOf(null)

    override fun observeMovements(fromPlaceId: String?, toPlaceId: String?): Flow<List<Movement>> = flowOf(emptyList())

    override fun observeMovement(id: String): Flow<Movement?> = flowOf(null)

    override suspend fun savePlace(place: Place) = error("unused")

    override suspend fun saveMovement(movement: Movement) = error("unused")

    override suspend fun deletePlace(id: String) = error("unused")

    override suspend fun deleteMovement(id: String) = error("unused")
}
