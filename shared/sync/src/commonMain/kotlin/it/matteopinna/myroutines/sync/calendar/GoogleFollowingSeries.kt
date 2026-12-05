package it.matteopinna.myroutines.sync.calendar

import it.matteopinna.myroutines.database.SelectGooglePending
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.daysUntil
import kotlinx.datetime.plus
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Instant

/** What Google sets on an event itself and a copy must not carry. */
private val SET_BY_GOOGLE =
    setOf(
        "kind",
        "id",
        "etag",
        "status",
        "htmlLink",
        "created",
        "updated",
        "iCalUID",
        "sequence",
        "creator",
        "organizer",
        "hangoutLink",
        "recurringEventId",
        "originalStartTime",
    )

/**
 * The series that continues [master] from [cut]: everything the master has (guests, reminders, colour,
 * conference), with the title, place, notes, times and rule wanted by [row]. Occurrences deleted from the cut on
 * stay deleted; changes made to single later occurrences are not carried over.
 */
internal fun followingSeries(
    id: String,
    row: SelectGooglePending,
    master: JsonObject,
    instance: JsonObject,
    cut: SeriesCut,
    instances: List<JsonObject>,
): JsonObject? {
    val current = instance.toRemoteEvent() ?: return null
    val length = master.length() ?: return null
    val unchanged =
        row.start_at == current.startAt && row.end_at - row.start_at == current.endAt - current.startAt
    val wanted = Instant.fromEpochMilliseconds(row.start_at).toLocalDateTime(cut.zone)
    val shiftDays =
        if (unchanged) {
            0
        } else {
            Instant
                .fromEpochMilliseconds(current.startAt)
                .toLocalDateTime(cut.zone)
                .date
                .daysUntil(wanted.date)
        }
    val move = SeriesMove(shiftDays, wanted.time.takeUnless { unchanged || cut.allDay })
    val start = cut.moved(move)
    val duration = if (unchanged) length else (row.end_at - row.start_at).milliseconds
    val lines =
        (master.recurrenceLines() + instances.cancelledFrom(cut)).startingAt(
            cut,
            move,
            wantedRule = row.pending_rule?.takeIf { it.isNotBlank() && it != master.ruleLines() },
            occurrencesBefore = occurrencesBefore(master.recurrenceLines(), instances, cut),
        )
    return JsonObject(
        master.filterKeys { it !in SET_BY_GOOGLE } +
            mapOf(
                "id" to JsonPrimitive(id),
                "status" to JsonPrimitive("confirmed"),
                "summary" to JsonPrimitive(row.title),
                "description" to JsonPrimitive(row.notes),
                "location" to JsonPrimitive(row.location),
                "start" to moment(start, cut),
                "end" to moment(start + duration, cut),
                "recurrence" to JsonArray(lines.map(::JsonPrimitive)),
            ),
    )
}

private fun SeriesCut.moved(move: SeriesMove): Instant {
    val local = at.toLocalDateTime(zone)
    return LocalDateTime(local.date.plus(move.days, DateTimeUnit.DAY), move.time ?: local.time).toInstant(zone)
}

private fun JsonObject.length(): Duration? {
    val start = momentAt("start") ?: return null
    return (momentAt("end") ?: return null) - start
}

private fun moment(at: Instant, cut: SeriesCut): JsonObject =
    buildJsonObject {
        if (cut.allDay) {
            put("date", at.toLocalDateTime(TimeZone.UTC).date.toString())
        } else {
            put("dateTime", at.toString())
            put("timeZone", cut.zone.id)
        }
    }
