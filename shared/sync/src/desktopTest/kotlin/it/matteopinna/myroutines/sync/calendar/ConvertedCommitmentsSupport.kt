package it.matteopinna.myroutines.sync.calendar

import it.matteopinna.myroutines.core.project.ProjectCalendarEventReference
import it.matteopinna.myroutines.core.time.SystemZoneProvider
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.toInstant

internal const val COMMITMENT_OWNER = "calendar-owner@example.com"
internal const val COMMITMENT_EVENT = "commitment-1"
internal const val COMMITMENT_TASK = "task-1"

internal fun millis(local: String) =
    LocalDateTime.parse(local).toInstant(SystemZoneProvider.current()).toEpochMilliseconds()

internal fun GoogleCalendarSyncFixture.convert(day: String, minute: Int, writable: Boolean = true, guests: Int = 0) {
    val role = if (writable) "owner" else "reader"
    queries.insertCalendar(
        "cal",
        COMMITMENT_OWNER,
        "Mio",
        0,
        role,
        1,
        1,
        if (writable) 1 else 0,
        clock.millis,
        clock.millis,
    )
    val start = millis("2026-11-28T10:00")
    queries.insertEvent(
        "e1",
        "cal",
        COMMITMENT_EVENT,
        "etag",
        "Dentista",
        "",
        "",
        start,
        start + 3_600_000,
        null,
        null,
        "Europe/Rome",
        1,
        null,
        guests.toLong(),
        1,
        null,
        null,
        clock.millis,
        clock.millis,
    )
    database.taskQueries.insert(
        COMMITMENT_TASK,
        null,
        "Dentista",
        "",
        "TODO",
        0,
        0,
        null,
        0,
        day,
        60,
        0,
        null,
        clock.millis,
        clock.millis,
        null,
        null,
        "TARGET",
        null,
        null,
    )
    database.taskQueries.setKind("TIMED", minute.toLong(), null, 0, COMMITMENT_TASK)
    database.taskQueries.setOrigin(
        ProjectCalendarEventReference.google(COMMITMENT_OWNER, COMMITMENT_EVENT).encode(),
        clock.millis,
        COMMITMENT_TASK,
    )
}
