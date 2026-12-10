package it.matteopinna.myroutines.sync.travel

import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.parameter
import io.ktor.http.HttpHeaders
import it.matteopinna.myroutines.core.travel.PlaceHit
import it.matteopinna.myroutines.core.travel.PlaceSearch
import it.matteopinna.myroutines.core.travel.PlaceSearchResult
import it.matteopinna.myroutines.core.travel.PlaceSource
import kotlinx.serialization.json.JsonObject
import kotlin.coroutines.cancellation.CancellationException

private const val URL = "https://api.heigit.org/pelias/v1/search"
private const val RESULTS = 5

/** Search on OpenStreetMap data through openrouteservice, with the same key as the travel times. */
internal class OpenRoutePlaces(
    private val http: HttpClient,
    private val key: () -> String?,
) : PlaceSearch {
    override val available: Boolean get() = key() != null

    override suspend fun find(text: String): PlaceSearchResult {
        val key = key() ?: return PlaceSearchResult.NoKey
        return try {
            val answer =
                http
                    .get(URL) {
                        header(HttpHeaders.Authorization, key)
                        parameter("text", text)
                        parameter("size", RESULTS)
                    }.jsonBody()
            val hits = answer.list("features").mapNotNull { (it as? JsonObject)?.child("properties")?.hit() }
            PlaceSearchResult.Found(hits, PlaceSource.OPENSTREETMAP)
        } catch (error: CancellationException) {
            throw error
        } catch (_: RefusedException) {
            PlaceSearchResult.Refused
        } catch (_: Exception) {
            PlaceSearchResult.Unavailable
        }
    }

    private fun JsonObject.hit() =
        PlaceHit(
            name = text("name"),
            street = text("street"),
            number = text("housenumber"),
            postcode = text("postalcode"),
            town = text("localadmin").ifBlank { text("locality") },
            // In the Italian data "region" is the province.
            province = text("region_a").ifBlank { text("region") },
            country = text("country"),
        )
}
