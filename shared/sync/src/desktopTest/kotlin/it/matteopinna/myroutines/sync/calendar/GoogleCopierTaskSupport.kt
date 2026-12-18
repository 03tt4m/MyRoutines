package it.matteopinna.myroutines.sync.calendar

/** Inserts a planned task for the copier tests. */
internal fun GoogleCopierFixture.task(minutes: Long, minute: Long?, category: String? = null) {
    database.taskQueries.insert(
        eventId,
        null,
        "Studio",
        "",
        "TODO",
        0,
        0,
        null,
        0,
        "2026-11-30",
        minutes,
        0,
        null,
        clock.millis,
        clock.millis,
        null,
        category,
        "TARGET",
        null,
        null,
    )
    database.taskQueries.setKind("TIMED", minute, null, 0, eventId)
}
