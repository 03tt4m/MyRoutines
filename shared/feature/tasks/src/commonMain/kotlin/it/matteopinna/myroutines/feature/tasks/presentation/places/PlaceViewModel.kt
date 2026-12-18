package it.matteopinna.myroutines.feature.tasks.presentation.places

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.core.travel.TravelMode
import it.matteopinna.myroutines.database.Movement
import it.matteopinna.myroutines.database.Place
import it.matteopinna.myroutines.database.PlaceAliases
import it.matteopinna.myroutines.database.PlaceRepository
import it.matteopinna.myroutines.database.TravelBook
import it.matteopinna.myroutines.designsystem.component.MessageQueue
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** ViewModel per luoghi e spostamenti (punto 25 spec §3). */
class PlaceViewModel(
    private val repository: PlaceRepository,
    private val travel: TravelBook? = null,
    private val aliases: PlaceAliases? = null,
) : ViewModel() {
    private val queue = MessageQueue()
    val messages = queue.messages

    val places: StateFlow<List<Place>> =
        repository.observeAllPlaces().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), emptyList())

    val movements: StateFlow<List<Movement>> =
        repository.observeMovements().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), emptyList())

    /** The locations written on Google that no service could place. */
    val waiting: StateFlow<List<String>> =
        (aliases?.observeWaiting() ?: flowOf(emptyList()))
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), emptyList())

    /** Saves the place written by hand for a location of Google, which stands for it from now on. */
    fun addForGoogle(location: String, title: String, address: String) {
        viewModelScope.launch {
            val saved = repository.savePlace(Place("", title, address.trim(), 0, 0, null, 0))
            queue.reportFailure(saved)
            if (saved is Outcome.Success) aliases?.remember(location, saved.value)
        }
    }

    /** The location of Google is a place already saved: from now on it stands for it. */
    fun mergeGoogle(location: String, placeId: String) {
        viewModelScope.launch { aliases?.remember(location, placeId) }
    }

    fun ignoreGoogle(location: String) {
        viewModelScope.launch { aliases?.ignore(location) }
    }

    /** Creates the place when [id] is blank, otherwise changes that one. */
    fun savePlace(id: String, title: String, address: String) {
        val moved = places.value.firstOrNull { it.id == id }?.address != address.trim()
        viewModelScope.launch {
            val saved =
                repository.savePlace(
                    Place(
                        id = id,
                        title = title,
                        address = address.trim(),
                        created_at = 0,
                        updated_at = 0,
                        deleted_at = null,
                        version = 0,
                    ),
                )
            queue.reportFailure(saved)
            // A new address changes the times of every trip to and from here; past events keep theirs.
            if (moved && saved is Outcome.Success) travel?.refresh(saved.value)
        }
    }

    fun saveMovement(fromPlaceId: String, toPlaceId: String, durationMinutes: Int, mode: TravelMode) {
        viewModelScope.launch {
            queue.reportFailure(
                repository.saveMovement(
                    Movement(
                        id = "",
                        from_place_id = fromPlaceId,
                        to_place_id = toPlaceId,
                        duration_minutes = durationMinutes.toLong(),
                        created_at = 0,
                        updated_at = 0,
                        deleted_at = null,
                        version = 0,
                        mode = mode.name,
                    ),
                ),
            )
        }
    }

    fun deletePlace(id: String) {
        viewModelScope.launch { queue.reportFailure(repository.deletePlace(id)) }
    }

    fun deleteMovement(id: String) {
        viewModelScope.launch { queue.reportFailure(repository.deleteMovement(id)) }
    }
}
