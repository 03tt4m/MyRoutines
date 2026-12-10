package it.matteopinna.myroutines.sync.travel

import io.ktor.client.HttpClient
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.content.TextContent
import it.matteopinna.myroutines.core.travel.PlaceHit
import it.matteopinna.myroutines.core.travel.PlaceSearch
import it.matteopinna.myroutines.core.travel.PlaceSearchResult
import it.matteopinna.myroutines.core.travel.PlaceSource
import it.matteopinna.myroutines.core.travel.TravelMode
import it.matteopinna.myroutines.core.travel.TravelResult
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonObject
import kotlin.coroutines.cancellation.CancellationException
import kotlin.math.ceil

private const val SEARCH_URL = "https://places.googleapis.com/v1/places:searchText"
private const val ROUTES_URL = "https://routes.googleapis.com/directions/v2:computeRoutes"

// Only these fields: asking for more would move the request to a dearer price (ADR 0050).
private const val SEARCH_FIELDS = "places.displayName,places.addressComponents"
private const val ROUTE_FIELDS = "routes.duration"
private const val RESULTS = 5
private const val SECONDS_PER_MINUTE = 60.0

/** Places (New) and Routes of Google Maps Platform, with the key of this build. */
internal class GoogleMapsService(
    private val http: HttpClient,
    private val key: String,
) : PlaceSearch {
    override val available: Boolean get() = key.isNotBlank()

    override suspend fun find(text: String): PlaceSearchResult {
        if (!available) return PlaceSearchResult.NoKey
        val body =
            buildJsonObject {
                put("textQuery", text)
                put("languageCode", "it")
                put("regionCode", "IT")
                put("pageSize", RESULTS)
            }
        return try {
            val hits = ask(SEARCH_URL, SEARCH_FIELDS, body).list("places").mapNotNull { (it as? JsonObject)?.hit() }
            PlaceSearchResult.Found(hits, PlaceSource.GOOGLE)
        } catch (error: CancellationException) {
            throw error
        } catch (_: RefusedException) {
            PlaceSearchResult.Refused
        } catch (_: Exception) {
            PlaceSearchResult.Unavailable
        }
    }

    suspend fun between(from: String, to: String, mode: TravelMode): TravelResult {
        if (!available) return TravelResult.NoKey
        val travelMode =
            when (mode) {
                TravelMode.CAR -> "DRIVE"
                TravelMode.BIKE -> "BICYCLE"
                TravelMode.FOOT -> "WALK"
                else -> return TravelResult.Unavailable
            }
        val body =
            buildJsonObject {
                putJsonObject("origin") { put("address", from) }
                putJsonObject("destination") { put("address", to) }
                put("travelMode", travelMode)
                put("regionCode", "it")
            }
        return try {
            val route = ask(ROUTES_URL, ROUTE_FIELDS, body).list("routes").firstOrNull() as? JsonObject
            // "601s"; an unknown address comes back with no route at all.
            val seconds = route?.text("duration")?.removeSuffix("s")?.toDoubleOrNull()
            if (route == null) {
                TravelResult.AddressNotFound
            } else {
                val minutes = ceil((seconds ?: 0.0) / SECONDS_PER_MINUTE).toInt().coerceAtLeast(1)
                TravelResult.Found(minutes, from, to)
            }
        } catch (error: CancellationException) {
            throw error
        } catch (_: RefusedException) {
            TravelResult.Refused
        } catch (_: Exception) {
            TravelResult.Unavailable
        }
    }

    private suspend fun ask(url: String, fields: String, body: JsonObject): JsonObject =
        http
            .post(url) {
                header("X-Goog-Api-Key", key)
                header("X-Goog-FieldMask", fields)
                setBody(TextContent(body.toString(), ContentType.Application.Json))
            }.jsonBody()

    private fun JsonObject.hit(): PlaceHit {
        val parts = list("addressComponents").mapNotNull { it as? JsonObject }

        fun part(type: String, field: String = "longText"): String =
            parts
                .firstOrNull { part -> part.list("types").any { (it as? JsonPrimitive)?.content == type } }
                ?.text(field)
                .orEmpty()
        return PlaceHit(
            name = child("displayName")?.text("text").orEmpty(),
            street = part("route"),
            number = part("street_number"),
            postcode = part("postal_code"),
            // In Italy level 3 is the comune; "locality" may be a frazione.
            town = part("administrative_area_level_3").ifBlank { part("locality") },
            province = part("administrative_area_level_2", "shortText"),
            country = part("country"),
        )
    }
}
