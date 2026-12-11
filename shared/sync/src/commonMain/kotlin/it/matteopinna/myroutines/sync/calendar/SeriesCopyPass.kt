package it.matteopinna.myroutines.sync.calendar

import it.matteopinna.myroutines.core.task.CalendarSeries
import it.matteopinna.myroutines.core.task.TaskSeriesCalendar
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.minus

/** What the series pass did, and the tasks whose copy it owns. */
internal class SeriesOutcome(
    val report: CopyReport,
    val claimed: Set<String>,
)

/**
 * A repeating task is one recurring event on Google (ADR 0052): Google draws the coming times by itself, and a
 * call is made only for what differs from the series.
 */
internal class SeriesCopyPass(
    private val database: MyRoutinesDatabase,
    private val source: TaskSeriesCalendar,
    private val api: GoogleCalendarApi,
    private val links: CopyLinks,
    private val reconciler: CopyReconciler,
) {
    suspend fun run(
        looks: SeriesLooks,
        writable: Set<String>,
        today: LocalDate,
        zone: TimeZone,
    ): SeriesOutcome {
        val series = source.series(today).associateBy { it.recurrenceId }
        val writer = SeriesSegmentWriter(api, links, reconciler, writable, today, zone)
        val stored = database.segments()
        val left = mutableSetOf<String>()
        (series.keys + stored.keys).forEach { id ->
            val wanted = series[id]?.let { wanted(it, looks, writable) }
            when {
                // Copy off or calendar out of reach: what is there stays as it is.
                series[id] != null && wanted == null -> left += id

                else -> writer.reconcile(id, series[id], wanted.orEmpty(), stored[id].orEmpty())
            }
        }
        val instances = SeriesInstances(database, api, links, reconciler, writable, today, zone)
        val segments = database.segments()
        series.values.forEach { item ->
            val own = segments[item.recurrenceId].orEmpty()
            item.occurrences.forEach { instances.reconcile(it, own, looks, item.recurrenceId in left) }
        }
        return SeriesOutcome(writer.report + instances.report, instances.claimed)
    }

    /** Null when this device cannot or should not touch the series now. */
    private suspend fun wanted(
        series: CalendarSeries,
        looks: SeriesLooks,
        writable: Set<String>,
    ): List<WantedSegment>? {
        val found = mutableListOf<WantedSegment>()
        series.stretches.forEachIndexed { index, stretch ->
            val content = stretch.content ?: return@forEachIndexed
            if (looks.isOff(content)) return@forEachIndexed
            val look = looks.of(stretch.taskId, content) ?: return@forEachIndexed
            if (look.calendar !in writable) return null
            val next = series.stretches.getOrNull(index + 1)?.start
            val end = next?.minus(1, DateTimeUnit.DAY) ?: series.until
            found += WantedSegment(stretch.start, end?.toString().orEmpty(), look)
        }
        return found
    }
}
