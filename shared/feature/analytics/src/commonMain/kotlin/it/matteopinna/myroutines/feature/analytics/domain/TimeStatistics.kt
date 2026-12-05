package it.matteopinna.myroutines.feature.analytics.domain

import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.number
import kotlinx.datetime.plus

private const val WEEK_MS = 7 * DAY_MS
private const val DAILY_BARS_MAX_DAYS = 62
private const val WEEKLY_BARS_MAX_DAYS = 190

/** How tracked time spreads over the buckets of a period and over the hours of the week. */
internal object TimeStatistics {
    fun granularity(period: Period): Granularity =
        when {
            period.kind == PeriodKind.DAY -> Granularity.HOUR
            period.kind == PeriodKind.YEAR -> Granularity.MONTH
            period.days <= DAILY_BARS_MAX_DAYS -> Granularity.DAY
            period.days <= WEEKLY_BARS_MAX_DAYS -> Granularity.WEEK
            else -> Granularity.MONTH
        }

    fun timeline(period: Period, activities: List<ActivityRecord>): Timeline {
        val granularity = granularity(period)
        val starts = bucketStarts(period, granularity)
        val tracked = LongArray(starts.size)
        val focus = LongArray(starts.size)
        activities.filter { it.start.date in period }.forEach { activity ->
            val index =
                if (granularity == Granularity.HOUR) {
                    activity.start.hour
                } else {
                    starts.indexOfLast { it.first <= activity.start.date }
                }
            if (index >= 0) {
                tracked[index] += activity.durationMs
                if (activity.focus) focus[index] += activity.durationMs
            }
        }
        return Timeline(
            granularity,
            starts.mapIndexed { i, (start, hour) -> TimeBucket(start, hour, tracked[i], focus[i]) },
        )
    }

    private fun bucketStarts(period: Period, granularity: Granularity): List<Pair<LocalDate, Int?>> =
        when (granularity) {
            Granularity.HOUR -> {
                (0 until Heatmap.HOURS).map { period.start to it }
            }

            Granularity.DAY -> {
                period.dates.map { it to null }
            }

            Granularity.WEEK -> {
                generateSequence(Period.of(PeriodKind.WEEK, period.start).start) { it.plus(1, DateTimeUnit.WEEK) }
                    .takeWhile { it <= period.end }
                    .map { (if (it < period.start) period.start else it) to null }
                    .toList()
            }

            Granularity.MONTH -> {
                generateSequence(LocalDate(period.start.year, period.start.month.number, 1)) {
                    it.plus(1, DateTimeUnit.MONTH)
                }.takeWhile { it <= period.end }
                    .map { (if (it < period.start) period.start else it) to null }
                    .toList()
            }
        }

    /** Spreads every entry over the hours it covered, from its start, so a two-hour session fills two cells. */
    fun heatmap(activities: List<ActivityRecord>): Heatmap {
        val cells = Array(Heatmap.DAYS) { LongArray(Heatmap.HOURS) }
        activities.forEach { activity -> spread(activity.start, activity.durationMs) { d, h, ms -> cells[d][h] += ms } }
        return Heatmap(cells.map { it.toList() })
    }

    fun spread(start: LocalDateTime, durationMs: Long, add: (day: Int, hour: Int, ms: Long) -> Unit) {
        var at =
            start.dayOfWeek.ordinal * DAY_MS + start.hour * HOUR_MS + start.minute * MINUTE_MS +
                start.second * 1_000L
        var left = durationMs.coerceAtMost(WEEK_MS)
        while (left > 0) {
            val chunk = minOf(left, HOUR_MS - at % HOUR_MS)
            add((at / DAY_MS).toInt(), ((at % DAY_MS) / HOUR_MS).toInt(), chunk)
            left -= chunk
            at = (at + chunk) % WEEK_MS
        }
    }
}
