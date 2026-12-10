package it.matteopinna.myroutines.sync.travel

import io.ktor.client.HttpClient
import it.matteopinna.myroutines.core.travel.PlaceSearch
import it.matteopinna.myroutines.core.travel.PlaceSearchResult
import it.matteopinna.myroutines.core.travel.TravelMode
import it.matteopinna.myroutines.core.travel.TravelResult
import it.matteopinna.myroutines.core.travel.TravelTimes
import it.matteopinna.myroutines.sync.auth.SessionStore
import it.matteopinna.myroutines.sync.config.SyncConfig

/** Google Maps first; openrouteservice when Google has no key or does not answer (ADR 0050). */
class MapServices(
    http: HttpClient,
    store: SessionStore,
    config: SyncConfig,
) : TravelTimes,
    PlaceSearch {
    private val google = GoogleMapsService(http, config.mapsKey.trim())
    private val open = OpenRouteService(http, store, config.travelKey)
    private val openPlaces = OpenRoutePlaces(http, open::key)

    override fun hasKey(): Boolean = google.available || open.hasKey()

    override val hasBuiltInKey: Boolean get() = open.hasBuiltInKey || (google.available && !open.hasKey())

    /** The key typed in the app is the openrouteservice one. */
    override fun setKey(key: String) = open.setKey(key)

    override suspend fun between(from: String, to: String, mode: TravelMode): TravelResult {
        val first = google.between(from, to, mode)
        if (first is TravelResult.Found) return first
        val second = open.between(from, to, mode)
        return if (second == TravelResult.NoKey) first else second
    }

    override val available: Boolean get() = hasKey()

    override suspend fun find(text: String): PlaceSearchResult {
        val first = google.find(text)
        if (first is PlaceSearchResult.Found && first.hits.isNotEmpty()) return first
        val second = openPlaces.find(text)
        return if (second == PlaceSearchResult.NoKey) first else second
    }
}
