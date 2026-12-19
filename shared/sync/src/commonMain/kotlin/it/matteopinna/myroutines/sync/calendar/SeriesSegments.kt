package it.matteopinna.myroutines.sync.calendar

import it.matteopinna.myroutines.core.task.CalendarSeries
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.minus
import kotlinx.serialization.json.JsonObject

/**
 * One recurring event on Google, as its google_copy row remembers it: "series:recurrence:start", and in the
 * hash what was sent, so that closing it needs nothing else.
 */
internal data class Segment(
    val key: String,
    val start: LocalDate,
    val calendar: String,
    val signature: String,
    val minute: Int,
    val until: String,
    val rule: String,
) {
    val hash: String get() = "$signature|$minute|$until|$rule"

    fun covers(date: LocalDate): Boolean = date >= start && (until.isEmpty() || date.toString() <= until)

    fun over(today: LocalDate): Boolean = until.isNotEmpty() && until < today.toString()
}

/** A stretch of a series that should be on Google. */
internal data class WantedSegment(
    val start: LocalDate,
    val until: String,
    val look: SeriesLook,
)

internal fun MyRoutinesDatabase.segments(): Map<String, List<Segment>> =
    googleCopyQueries
        .selectLiveCopies()
        .executeAsList()
        .filter { it.id.startsWith(SERIES_COPY_PREFIX) }
        .mapNotNull { row ->
            val parts = row.content_hash.split('|', limit = 4)
            val minute = parts.getOrNull(1)?.toIntOrNull() ?: return@mapNotNull null
            Segment(
                key = row.id,
                start = LocalDate.parse(row.id.substringAfterLast(':')),
                calendar = row.calendar_id,
                signature = parts[0],
                minute = minute,
                until = parts[2],
                rule = parts[3],
            )
        }.sortedBy { it.start }
        .groupBy { it.key.removePrefix(SERIES_COPY_PREFIX).substringBeforeLast(':') }

/**
 * Keeps the recurring events of one series in line with the app using as few calls as it can: nothing when
 * nothing changed, one to change what has not started yet, two to change a series from today on, which keeps
 * the past as it was (like "this and the following" in Google Calendar).
 */
internal class SeriesSegmentWriter(
    private val api: GoogleCalendarApi,
    private val links: CopyLinks,
    private val reconciler: CopyReconciler,
    private val writable: Set<String>,
    private val today: LocalDate,
    private val zone: TimeZone,
) {
    var report = CopyReport()
        private set

    suspend fun reconcile(
        recurrenceId: String,
        series: CalendarSeries?,
        wanted: List<WantedSegment>,
        old: List<Segment>,
    ) {
        val live = old.filterNot { it.over(today) }.toMutableList()
        wanted.forEachIndexed { index, segment ->
            // The first one carries on the event already running; later ones have their own day.
            val found =
                if (index == 0) {
                    live.lastOrNull { it.start <= segment.start }
                } else {
                    live.firstOrNull { it.start == segment.start }
                }
            found?.let(live::remove)
            write(recurrenceId, series!!.rule, segment, found)
        }
        live.forEach { retire(it) }
    }

    private suspend fun write(recurrenceId: String, rule: String, wanted: WantedSegment, found: Segment?) {
        val look = wanted.look
        val same =
            found != null &&
                found.signature == look.signature &&
                found.rule == rule &&
                found.calendar == look.calendar
        when {
            same -> {
                if (found!!.until != wanted.until) end(found, wanted.until)
            }

            found != null && found.start == wanted.start && found.calendar == look.calendar -> {
                val changed =
                    found.copy(signature = look.signature, minute = look.minute, until = wanted.until, rule = rule)
                send(changed, look, exists = true)
            }

            else -> {
                found?.let { retire(it) }
                val key = "$SERIES_COPY_PREFIX$recurrenceId:${wanted.start}"
                val added = Segment(key, wanted.start, look.calendar, look.signature, look.minute, wanted.until, rule)
                send(added, look, exists = false)
            }
        }
    }

    private suspend fun send(segment: Segment, look: SeriesLook, exists: Boolean) {
        if (segment.calendar !in writable) return
        val recurrence = SeriesEvents.recurrence(segment.rule, segment.until, zone, segment.minute == ALL_DAY_MINUTE)
        call(segment.key) {
            val body = look.body(SeriesEvents.uuid(segment.key), segment.start, recurrence)
            val id = SeriesEvents.googleId(segment.key)
            // One call for an event already there; one gone from Google is made again.
            val updated = if (exists) api.patch(segment.calendar, id, null, JsonObject(body - "id"), false) else null
            if (updated == null) api.upsert(segment.calendar, id, body)
            links.save(segment.key, segment.calendar, segment.hash)
            report = report.copy(copied = report.copied + 1)
        }
    }

    /** Gone before it starts; otherwise it stops yesterday and stays as history. */
    private suspend fun retire(segment: Segment) {
        if (segment.start >= today) {
            call(segment.key) {
                links.remove(segment.key, segment.calendar, writable)
                report = report.copy(removed = report.removed + 1)
            }
        } else {
            end(segment, today.minus(1, DateTimeUnit.DAY).toString())
        }
    }

    private suspend fun end(segment: Segment, until: String) {
        if (segment.calendar !in writable) return
        val ended = segment.copy(until = until)
        val body =
            JsonObject(
                mapOf("recurrence" to SeriesEvents.recurrence(ended.rule, until, zone, ended.minute == ALL_DAY_MINUTE)),
            )
        call(segment.key) {
            api.patch(segment.calendar, SeriesEvents.googleId(segment.key), null, body, notifyGuests = false)
            links.save(ended.key, ended.calendar, ended.hash)
            report = report.copy(copied = report.copied + 1)
        }
    }

    private suspend fun call(key: String, action: suspend () -> Unit) {
        report =
            reconciler.tryOn(report, key) {
                action()
                report
            }
    }
}
