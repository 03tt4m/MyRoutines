package it.matteopinna.myroutines.sync.calendar

import kotlinx.serialization.json.JsonObject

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
