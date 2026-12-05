package it.matteopinna.myroutines.sync.calendar

import io.ktor.client.HttpClient
import io.ktor.http.HttpMethod
import io.ktor.http.encodeURLParameter
import io.ktor.http.encodeURLPathPart
import it.matteopinna.myroutines.sync.remote.CloudException
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlin.time.Instant

/** Google Calendar API v3 over REST: free, quota per project far above one person's use. */
internal class GoogleCalendarApi(
    http: HttpClient,
    tokens: CalendarTokens,
) {
    private val calls = GoogleCalendarCalls(http, tokens)

    suspend fun calendars(): List<RemoteCalendar> {
        val items = mutableListOf<JsonObject>()
        var pageToken: String? = null
        do {
            val query =
                listOfNotNull("maxResults" to "250", pageToken?.let { "pageToken" to it })
            val page = calls.call(HttpMethod.Get, "$BASE/users/me/calendarList${query.asQuery()}").jsonObject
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
                    calls.call(HttpMethod.Get, "${eventsUrl(calendarId)}${query.asQuery()}").jsonObject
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
            calls.call(HttpMethod.Get, "${eventsUrl(calendarId)}/${eventId.encodeURLPathPart()}").jsonObject
        } catch (error: CloudException.Server) {
            if (error.status == HTTP_NOT_FOUND || error.status == HTTP_GONE) null else throw error
        }

    suspend fun insert(calendarId: String, body: JsonObject, notifyGuests: Boolean): JsonObject =
        calls.call(HttpMethod.Post, eventsUrl(calendarId) + notify(notifyGuests).asQuery(), body.toString()).jsonObject

    /**
     * Creates or replaces the event with the id in [body] (copies of internal events and split series, ADR 0008):
     * Google answers 409 to a second insert with the same id, then the whole event is replaced, a cancelled one
     * revived. Conference and attachments in [body] are kept.
     */
    suspend fun upsert(
        calendarId: String,
        eventId: String,
        body: JsonObject,
        notifyGuests: Boolean = false,
    ): JsonObject {
        val query = (notify(notifyGuests) + keep(body)).asQuery()
        return try {
            calls.call(HttpMethod.Post, eventsUrl(calendarId) + query, body.toString())
        } catch (error: CloudException.Server) {
            if (error.status != HTTP_CONFLICT) throw error
            calls.call(HttpMethod.Put, "${eventsUrl(calendarId)}/${eventId.encodeURLPathPart()}$query", body.toString())
        }.jsonObject
    }

    /** The occurrences of a series that start before [until], deleted ones included. */
    suspend fun instances(calendarId: String, seriesId: String, until: Instant): List<JsonObject> {
        val items = mutableListOf<JsonObject>()
        var pageToken: String? = null
        do {
            val query =
                listOfNotNull(
                    "showDeleted" to "true",
                    "maxResults" to "2500",
                    "timeMax" to until.toString(),
                    pageToken?.let { "pageToken" to it },
                )
            val url = "${eventsUrl(calendarId)}/${seriesId.encodeURLPathPart()}/instances${query.asQuery()}"
            val page = calls.call(HttpMethod.Get, url).jsonObject
            page["items"]?.jsonArray?.forEach { items += it.jsonObject }
            pageToken = page.string("nextPageToken")
        } while (pageToken != null)
        return items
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
            calls
                .call(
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
            calls.call(HttpMethod.Post, "${eventsUrl(calendarId)}/${eventId.encodeURLPathPart()}/move$query").jsonObject
        } catch (error: CloudException.Server) {
            if (error.status == HTTP_NOT_FOUND || error.status == HTTP_GONE) null else throw error
        }

    /** Deleting an event that is already gone is not an error. */
    suspend fun delete(calendarId: String, eventId: String, notifyGuests: Boolean) {
        try {
            calls.call(
                HttpMethod.Delete,
                "${eventsUrl(calendarId)}/${eventId.encodeURLPathPart()}${notify(notifyGuests).asQuery()}",
            )
        } catch (error: CloudException.Server) {
            if (error.status != HTTP_NOT_FOUND && error.status != HTTP_GONE) throw error
        }
    }

    private fun eventsUrl(calendarId: String) = "$BASE/calendars/${calendarId.encodeURLPathPart()}/events"

    private fun notify(guests: Boolean) = listOf("sendUpdates" to if (guests) "all" else "none")

    private fun keep(body: JsonObject) =
        listOfNotNull(
            ("conferenceDataVersion" to "1").takeIf { "conferenceData" in body },
            ("supportsAttachments" to "true").takeIf { "attachments" in body },
        )

    private fun List<Pair<String, String>>.asQuery(): String =
        if (isEmpty()) "" else "?" + joinToString("&") { (name, value) -> "$name=${value.encodeURLParameter()}" }

    private companion object {
        const val BASE = "https://www.googleapis.com/calendar/v3"
        const val HTTP_NOT_FOUND = 404
        const val HTTP_CONFLICT = 409
        const val HTTP_GONE = 410
        const val HTTP_PRECONDITION_FAILED = 412
    }
}
