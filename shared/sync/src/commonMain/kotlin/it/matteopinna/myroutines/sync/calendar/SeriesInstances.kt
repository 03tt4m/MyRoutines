package it.matteopinna.myroutines.sync.calendar

import it.matteopinna.myroutines.core.task.SeriesDate
import it.matteopinna.myroutines.database.Google_copy
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.minus
import kotlinx.serialization.json.JsonObject

private const val PLAIN = "P"
private const val CHANGED = "X"
private const val DONE_DAYS = 7

/** One occurrence as it should be drawn by its recurring event. */
private class Wanted(
    val segment: Segment,
    val date: SeriesDate,
    /** Null when the occurrence is not to be shown. */
    val look: SeriesLook?,
) {
    /** Reads as the series: there is nothing to send. */
    val plain = look != null && date.day == date.date && look.signature == segment.signature

    val hash =
        "$SERIES_MARK${if (plain) PLAIN else CHANGED}|" +
            "${segment.start}|${segment.signature}|${date.day}|${look?.signature}"
}

/** The occurrences already created: nothing to send for the ones that read as their series. */
internal class SeriesInstances(
    private val database: MyRoutinesDatabase,
    private val api: GoogleCalendarApi,
    private val links: CopyLinks,
    private val reconciler: CopyReconciler,
    private val writable: Set<String>,
    private val today: LocalDate,
    private val zone: TimeZone,
) {
    var report = CopyReport()
        private set
    val claimed = mutableSetOf<String>()

    suspend fun reconcile(date: SeriesDate, segments: List<Segment>, looks: SeriesLooks, frozen: Boolean) {
        val stored =
            database.googleCopyQueries
                .selectCopy(TASK_COPY_PREFIX + date.taskId)
                .executeAsOneOrNull()
                ?.takeIf { it.deleted_at == null }
        val marked = stored?.content_hash?.startsWith(SERIES_MARK) == true
        val segment = segmentOf(date, segments, stored, marked)
        if (segment == null || segment.calendar !in writable || frozen) {
            if (marked && date.date < today) claimed += date.taskId
            return
        }
        claimed += date.taskId
        val look =
            date.content?.let { looks.of(date.taskId, it, date.done) }?.takeIf {
                !date.removed &&
                    date.day != null
            }
        val wanted = Wanted(segment, date, look)
        if (stored?.content_hash != wanted.hash) send(wanted, stored, marked)
    }

    /** Past occurrences with an event of their own keep it: only new times are drawn by the series. */
    private fun segmentOf(date: SeriesDate, segments: List<Segment>, stored: Google_copy?, marked: Boolean): Segment? {
        // A completed one in the last days gets its tick even if it was never drawn on its own.
        val recentlyDone = date.done && date.date >= today.minus(DONE_DAYS, DateTimeUnit.DAY)
        val ahead = (stored == null || date.date >= today || recentlyDone) && date.onRule
        return segments.lastOrNull { it.covers(date.date) }?.takeIf { marked || ahead }
    }

    private suspend fun send(wanted: Wanted, stored: Google_copy?, marked: Boolean) {
        val segment = wanted.segment
        val date = wanted.date
        val id = SeriesEvents.instanceId(segment.key, date.date, segment.minute, zone)
        val wasChanged = stored?.content_hash?.startsWith(SERIES_MARK + CHANGED) == true
        report =
            reconciler.tryOn(report, id) {
                // The mark first: removing the old event must not look like a deletion made by the user.
                links.save(TASK_COPY_PREFIX + date.taskId, segment.calendar, wanted.hash)
                if (stored != null && !marked && stored.calendar_id in writable) {
                    api.delete(stored.calendar_id, EventCopies.googleId(date.taskId), notifyGuests = false)
                }
                when {
                    wanted.look == null -> {
                        api.delete(segment.calendar, id, notifyGuests = false)
                        report.copy(removed = report.removed + 1)
                    }

                    // Nothing to send, unless it was changed before and now goes back.
                    wanted.plain && !wasChanged -> {
                        report
                    }

                    else -> {
                        val body = wanted.look.body(SeriesEvents.uuid(segment.key), date.day!!)
                        api.patch(segment.calendar, id, null, JsonObject(body - "id"), notifyGuests = false)
                        report.copy(copied = report.copied + 1)
                    }
                }
            }
    }
}
