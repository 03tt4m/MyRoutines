package it.matteopinna.myroutines.sync.calendar

import io.ktor.client.HttpClient
import io.ktor.client.request.header
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.encodeURLParameter
import io.ktor.http.encodeURLPathPart
import it.matteopinna.myroutines.sync.remote.CloudException
import it.matteopinna.myroutines.sync.remote.jsonCall
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlin.time.Instant

/** A calendar of the account, as listed by Google. */
internal data class RemoteCalendar(
    val googleId: String,
    val title: String,
    val color: Int,
    val accessRole: String,
    val primary: Boolean,
    val shownInGoogle: Boolean,
)

internal class EventPage(
    val events: List<JsonObject>,
    val syncToken: String?,
)

/** The sync token is too old (HTTP 410): the calendar must be downloaded again from scratch. */
internal class SyncTokenExpired : Exception("Sync token expired")

/** The event changed on Google since the version the local edit started from (HTTP 412). */
internal class EventChanged : Exception("Event changed on Google")

/** Google Calendar API v3 over REST: free, quota per project far above one person's use. */
internal class GoogleCalendarApi(
    private val http: HttpClient,
    private val tokens: CalendarTokens,
) {
    suspend fun calendars(): List<RemoteCalendar> {
        val items = mutableListOf<JsonObject>()
        var pageToken: String? = null
        do {
            val query =
                listOfNotNull("maxResults" to "250", pageToken?.let { "pageToken" to it })
            val page = call(HttpMethod.Get, "$BASE/users/me/calendarList${query.asQuery()}").jsonObject
            page["items"]?.jsonArray?.forEach { items += it.jsonObject }
            pageToken = page.string("nextPageToken")
        } while (pageToken != null)
        return items
            .filter { it.string("deleted") != "true" }
            .map { item ->
                RemoteCalendar(
                    googleId = item.string("id").orEmpty(),
                    title = item.string("summaryOverride") ?: item.string("summary").orEmpty(),
                    color = parseColor(item.string("backgroundColor")),
                    accessRole = item.string("accessRole") ?: "reader",
                    primary = item.string("primary") == "true",
                    shownInGoogle = item.string("selected") == "true" && item.string("hidden") != "true",
                )
            }.filter { it.googleId.isNotBlank() }
    }

    /**
     * Every page of the calendar's events, expanded into single occurrences. A full download takes the
     * window [from]..[to]; an incremental one takes [syncToken] alone, as Google requires.
     */
    suspend fun events(calendarId: String, syncToken: String?, from: Instant?, to: Instant?): EventPage {
        val events = mutableListOf<JsonObject>()
        var pageToken: String? = null
        var nextSyncToken: String? = null
        do {
            val query =
                buildList {
                    add("singleEvents" to "true")
                    add("showDeleted" to "true")
                    add("maxResults" to "2500")
                    if (syncToken != null) {
                        add("syncToken" to syncToken)
                    } else {
                        from?.let { add("timeMin" to it.toString()) }
                        to?.let { add("timeMax" to it.toString()) }
                    }
                    pageToken?.let { add("pageToken" to it) }
                }
            val page =
                try {
                    call(HttpMethod.Get, "${eventsUrl(calendarId)}${query.asQuery()}").jsonObject
                } catch (error: CloudException.Server) {
                    if (error.status == HTTP_GONE) throw SyncTokenExpired()
                    throw error
                }
            page["items"]?.jsonArray?.forEach { events += it.jsonObject }
            pageToken = page.string("nextPageToken")
            nextSyncToken = page.string("nextSyncToken") ?: nextSyncToken
        } while (pageToken != null)
        return EventPage(events, nextSyncToken)
    }

    /** Null when the event no longer exists. */
    suspend fun event(calendarId: String, eventId: String): JsonObject? =
        try {
            call(HttpMethod.Get, "${eventsUrl(calendarId)}/${eventId.encodeURLPathPart()}").jsonObject
        } catch (error: CloudException.Server) {
            if (error.status == HTTP_NOT_FOUND || error.status == HTTP_GONE) null else throw error
        }

    suspend fun insert(calendarId: String, body: JsonObject, notifyGuests: Boolean): JsonObject =
        call(HttpMethod.Post, eventsUrl(calendarId) + notify(notifyGuests).asQuery(), body.toString()).jsonObject

    /**
     * Creates or replaces the event with the id in [body] (copies of internal events, ADR 0008): Google answers
     * 409 to a second insert with the same id, then the whole event is replaced, a cancelled one revived.
     */
    suspend fun upsert(calendarId: String, eventId: String, body: JsonObject) {
        try {
            call(HttpMethod.Post, eventsUrl(calendarId) + notify(false).asQuery(), body.toString())
        } catch (error: CloudException.Server) {
            if (error.status != HTTP_CONFLICT) throw error
            call(
                HttpMethod.Put,
                "${eventsUrl(calendarId)}/${eventId.encodeURLPathPart()}${notify(false).asQuery()}",
                body.toString(),
            )
        }
    }

    /** [EventChanged] when [etag] is no longer current; null when the event is gone. */
    suspend fun patch(
        calendarId: String,
        eventId: String,
        etag: String?,
        body: JsonObject,
        notifyGuests: Boolean,
    ): JsonObject? =
        try {
            call(
                HttpMethod.Patch,
                "${eventsUrl(calendarId)}/${eventId.encodeURLPathPart()}${notify(notifyGuests).asQuery()}",
                body.toString(),
                etag,
            ).jsonObject
        } catch (error: CloudException.Server) {
            when (error.status) {
                HTTP_PRECONDITION_FAILED -> throw EventChanged()
                HTTP_NOT_FOUND, HTTP_GONE -> null
                else -> throw error
            }
        }

    /** Moves the event to [destination] (both calendar ids on Google); null when the event is gone. */
    suspend fun move(calendarId: String, eventId: String, destination: String, notifyGuests: Boolean): JsonObject? =
        try {
            val query = (listOf("destination" to destination) + notify(notifyGuests)).asQuery()
            call(HttpMethod.Post, "${eventsUrl(calendarId)}/${eventId.encodeURLPathPart()}/move$query").jsonObject
        } catch (error: CloudException.Server) {
            if (error.status == HTTP_NOT_FOUND || error.status == HTTP_GONE) null else throw error
        }

    /** Deleting an event that is already gone is not an error. */
    suspend fun delete(calendarId: String, eventId: String, notifyGuests: Boolean) {
        try {
            call(
                HttpMethod.Delete,
                "${eventsUrl(calendarId)}/${eventId.encodeURLPathPart()}${notify(notifyGuests).asQuery()}",
            )
        } catch (error: CloudException.Server) {
            if (error.status != HTTP_NOT_FOUND && error.status != HTTP_GONE) throw error
        }
    }

    /** One call with a fresh token; a refused token is dropped and the call tried once more. */
    private suspend fun call(
        method: HttpMethod,
        url: String,
        body: String? = null,
        ifMatch: String? = null,
    ): JsonElement {
        val token = tokens.accessToken()
        return try {
            send(method, url, body, ifMatch, token)
        } catch (_: CloudException.SignedOut) {
            tokens.invalidate(token)
            send(method, url, body, ifMatch, tokens.accessToken())
        }
    }

    private suspend fun send(
        method: HttpMethod,
        url: String,
        body: String?,
        ifMatch: String?,
        token: String,
    ): JsonElement =
        try {
            http.jsonCall(method, url, body) {
                header(HttpHeaders.Authorization, "Bearer $token")
                ifMatch?.let { header(HttpHeaders.IfMatch, it) }
            }
        } catch (error: CloudException.Server) {
            val detail = error.message.orEmpty()
            // Calendar reports its rate limits as 403 with a reason, not as 429.
            if (error.status == HTTP_FORBIDDEN && RATE_LIMITED.any { it in detail }) {
                throw CloudException.QuotaExceeded()
            }
            // The user unticked the calendar on Google's consent page: only a new consent fixes it.
            if (error.status == HTTP_FORBIDDEN && CALENDAR_SCOPE_MISSING.any { it in detail }) {
                throw CloudException.SignedOut(detail)
            }
            throw error
        }

    private fun eventsUrl(calendarId: String) = "$BASE/calendars/${calendarId.encodeURLPathPart()}/events"

    private fun notify(guests: Boolean) = listOf("sendUpdates" to if (guests) "all" else "none")

    private fun List<Pair<String, String>>.asQuery(): String =
        if (isEmpty()) "" else "?" + joinToString("&") { (name, value) -> "$name=${value.encodeURLParameter()}" }

    private companion object {
        const val BASE = "https://www.googleapis.com/calendar/v3"
        const val HTTP_FORBIDDEN = 403
        const val HTTP_NOT_FOUND = 404
        const val HTTP_CONFLICT = 409
        const val HTTP_GONE = 410
        const val HTTP_PRECONDITION_FAILED = 412
        val RATE_LIMITED = listOf("Rate Limit", "rateLimitExceeded", "usageLimits", "Quota")
    }
}

internal fun JsonObject.string(name: String): String? =
    (this[name] as? kotlinx.serialization.json.JsonPrimitive)?.content

/** Google's "#rrggbb" as an opaque ARGB color; 0 (theme default) when missing. */
internal fun parseColor(value: String?): Int {
    val hex = value?.removePrefix("#")?.takeIf { it.length == 6 } ?: return 0
    return hex.toLongOrNull(16)?.let { (0xFF000000 or it).toInt() } ?: 0
}
