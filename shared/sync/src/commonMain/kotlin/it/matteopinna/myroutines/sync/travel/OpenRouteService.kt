package it.matteopinna.myroutines.sync.travel

import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.parameter
import io.ktor.http.HttpHeaders
import it.matteopinna.myroutines.core.travel.TravelMode
import it.matteopinna.myroutines.core.travel.TravelResult
import it.matteopinna.myroutines.core.travel.TravelTimes
import it.matteopinna.myroutines.sync.auth.SessionStore
import it.matteopinna.myroutines.sync.auth.StoredSession
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlin.math.ceil

private const val BASE = "https://api.heigit.org"
private const val OWNER = "openrouteservice"
private const val SECONDS_PER_MINUTE = 60.0

private data class Spot(
    val label: String,
    val longitude: Double,
    val latitude: Double,
)

/**
 * openrouteservice on HeiGIT (ADR 0041), with the user's own free key kept in protected storage. Only the
 * two addresses leave the device, and only when the user asks for a time.
 */
class OpenRouteService(
    private val http: HttpClient,
    private val store: SessionStore,
    private val builtInKey: String = "",
) : TravelTimes {
    override fun hasKey(): Boolean = key() != null

    override fun setKey(key: String) {
        if (key.isBlank()) store.clear() else store.save(StoredSession(OWNER, "", key.trim()))
    }

    override val hasBuiltInKey: Boolean get() = builtInKey.isNotBlank() && typedKey() == null

    private fun typedKey(): String? = store.load()?.takeIf { it.uid == OWNER }?.refreshToken

    internal fun key(): String? = typedKey() ?: builtInKey.trim().takeIf { it.isNotEmpty() }

    override suspend fun between(from: String, to: String, mode: TravelMode): TravelResult {
        val key = key() ?: return TravelResult.NoKey
        return try {
            val start = find(from, key)
            val end = find(to, key)
            if (start == null || end == null) TravelResult.AddressNotFound else route(start, end, mode, key)
        } catch (error: CancellationException) {
            throw error
        } catch (_: RefusedException) {
            TravelResult.Refused
        } catch (_: Exception) {
            // No network, a timeout or an answer that is not what the service documents.
            TravelResult.Unavailable
        }
    }

    private suspend fun find(address: String, key: String): Spot? {
        val answer =
            http
                .get("$BASE/pelias/v1/search") {
                    header(HttpHeaders.Authorization, key)
                    parameter("text", address)
                    parameter("size", 1)
                }.jsonBody()
        val feature = answer["features"]?.jsonArray?.firstOrNull()?.jsonObject ?: return null
        val point = feature.child("geometry")?.get("coordinates")?.jsonArray ?: return null
        val label =
            feature
                .child("properties")
                ?.get("label")
                ?.jsonPrimitive
                ?.content
        return Spot(label ?: address, point[0].number(), point[1].number())
    }

    private suspend fun route(start: Spot, end: Spot, mode: TravelMode, key: String): TravelResult {
        val profile =
            when (mode) {
                TravelMode.CAR -> "driving-car"
                TravelMode.BIKE -> "cycling-regular"
                TravelMode.FOOT -> "foot-walking"
                else -> return TravelResult.Unavailable
            }
        val answer =
            http
                .get("$BASE/openrouteservice/v2/directions/$profile") {
                    header(HttpHeaders.Authorization, key)
                    parameter("start", "${start.longitude},${start.latitude}")
                    parameter("end", "${end.longitude},${end.latitude}")
                }.jsonBody()
        val summary =
            answer["features"]
                ?.jsonArray
                ?.firstOrNull()
                ?.jsonObject
                ?.child("properties")
                ?.child("summary")
                ?: return TravelResult.Unavailable
        // The same point twice comes back without a duration.
        val seconds = summary["duration"]?.number() ?: 0.0
        val minutes = ceil(seconds / SECONDS_PER_MINUTE).toInt().coerceAtLeast(1)
        return TravelResult.Found(minutes, start.label, end.label)
    }

    private fun JsonElement.number(): Double = requireNotNull(jsonPrimitive.doubleOrNull)
}
