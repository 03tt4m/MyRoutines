package it.matteopinna.myroutines.feature.analytics.domain

import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.daysUntil
import kotlinx.datetime.number
import kotlinx.datetime.plus

private const val MINUTE_MS = 60_000L
private const val HOUR_MS = 60 * MINUTE_MS
private const val DAY_MS = 24 * HOUR_MS
private const val WEEK_MS = 7 * DAY_MS
private const val PERCENT = 100
private const val TENTHS = 10
private const val MAX_OVERRUNS = 3
private const val DAILY_BARS_MAX_DAYS = 62
private const val WEEKLY_BARS_MAX_DAYS = 190

/** Turns the raw data of a period into the numbers Statistics shows. Pure, so it is tested without a database. */
object Statistics {
    fun report(period: Period, data: AnalyticsData, previousData: AnalyticsData, today: LocalDate): Report {
        val previous = comparable(period, today)
        val draft =
            Report(
                period = period,
                previous = previous,
                totals = totals(period, data, today),
                previousTotals = totals(previous, previousData, today),
                timeline = timeline(period, data.activities),
                heatmap = heatmap(data.activities),
                focus = focus(data),
                plan = plan(period, data, today),
                routines = routines(data.runs),
                reviews = reviews(data.reviews),
                goals = goals(period, data),
                insights = emptyList(),
            )
        return draft.copy(insights = Insights.find(draft))
    }

    /**
     * The stretch of the previous period to compare with. While a period is still running only its first
     * days have happened, so it is compared with the same number of days of the one before.
     */
    fun comparable(period: Period, today: LocalDate): Period {
        val previous = period.previous()
        if (today !in period) return previous
        val elapsed = period.start.daysUntil(today) + 1
        val end = previous.start.plus(elapsed - 1, DateTimeUnit.DAY)
        return if (end < previous.end) previous.copy(end = end) else previous
    }

    fun totals(period: Period, data: AnalyticsData, today: LocalDate): Totals {
        val activities = data.activities.filter { it.start.date in period }
        val elapsed = period.dates.filter { it <= today }
        val byDay = activities.groupBy { it.start.date }.mapValues { (_, list) -> list.sumOf { it.durationMs } }
        val daily = elapsed.map { byDay[it] ?: 0L }
        return Totals(
            trackedMs = activities.sumOf { it.durationMs },
            focusMs = activities.filter { it.focus }.sumOf { it.durationMs },
            sessions = activities.size,
            activeDays = byDay.count { it.value > 0 },
            tasksDone = data.tasks.count { it.done && it.completedOn?.let { day -> day in period } == true },
            interruptions = activities.sumOf { it.interruptions },
            dailyMeanMs = if (daily.isEmpty()) 0 else daily.sum() / daily.size,
            dailyMedianMs = median(daily),
        )
    }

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

    private fun spread(start: LocalDateTime, durationMs: Long, add: (day: Int, hour: Int, ms: Long) -> Unit) {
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

    fun focus(data: AnalyticsData): FocusStats {
        val sessions = data.activities.filter { it.focus }
        val focusMs = sessions.sumOf { it.durationMs }
        val interruptions = sessions.sumOf { it.interruptions }
        val byHour = LongArray(Heatmap.HOURS)
        sessions.forEach { session -> spread(session.start, session.durationMs) { _, h, ms -> byHour[h] += ms } }
        return FocusStats(
            focusMs = focusMs,
            sessions = sessions.size,
            medianSessionMs = median(sessions.map { it.durationMs }),
            longestSessionMs = sessions.maxOfOrNull { it.durationMs } ?: 0,
            interruptions = interruptions,
            interruptionsPerHourTenths =
                if (focusMs >= HOUR_MS / 2) (interruptions * HOUR_MS * TENTHS / focusMs).toInt() else null,
            causes =
                data.interruptions
                    .groupBy { it.category }
                    .map { (cause, list) -> CauseCount(cause, list.size, list.sumOf { it.durationMs ?: 0L }) }
                    .sortedByDescending { it.count },
            outcomes = sessions.groupingBy { it.outcome }.eachCount(),
            focusByHour = byHour.toList(),
        )
    }

    fun plan(period: Period, data: AnalyticsData, today: LocalDate): PlanStats {
        val blocks = data.blocks.filter { it.day in period }
        val plannedDays = blocks.mapTo(mutableSetOf()) { it.day }
        val blockTasks = blocks.mapNotNullTo(mutableSetOf()) { it.taskId }
        val planned = data.tasks.filter { it.id in blockTasks || it.plannedDate?.let { day -> day in period } == true }
        val missed =
            data.tasks.count { task ->
                !task.done && listOfNotNull(task.plannedDate, task.dueDate).any { it in period && it < today }
            }
        val doneInPeriod = data.tasks.filter { it.done && it.completedOn?.let { day -> day in period } == true }
        val estimated = doneInPeriod.filter { (it.estimateMinutes ?: 0) > 0 && it.trackedMs > 0 }
        val ratios = estimated.map { it.trackedMs * PERCENT / (it.estimateMinutes!! * MINUTE_MS) }
        return PlanStats(
            plannedMs = blocks.sumOf { it.minutes.toLong() } * MINUTE_MS,
            trackedOnPlannedDaysMs = data.activities.filter { it.start.date in plannedDays }.sumOf { it.durationMs },
            plannedDays = plannedDays.size,
            plannedTasks = planned.size,
            plannedTasksDone = planned.count { it.done },
            missedTasks = missed,
            lateTasks =
                doneInPeriod.count { task ->
                    task.dueDate != null && task.completedOn != null &&
                        task.completedOn > task.dueDate
                },
            estimatedTasks = estimated.size,
            estimateMedianPercent = if (ratios.isEmpty()) null else median(ratios).toInt(),
            overruns =
                estimated
                    .map { EstimateGap(it.title, it.estimateMinutes!!, (it.trackedMs / MINUTE_MS).toInt()) }
                    .filter { it.actualMinutes > it.estimateMinutes }
                    .sortedByDescending { it.actualMinutes - it.estimateMinutes }
                    .take(MAX_OVERRUNS),
        )
    }

    fun routines(runs: List<RoutineRunRecord>): List<RoutineStats> =
        runs
            .filter { it.state.finished }
            .groupBy { it.routineId }
            .map { (id, list) ->
                RoutineStats(
                    routineId = id,
                    title = list.maxBy { it.day }.title,
                    runs = list.size,
                    completed = list.count { it.state == RunState.COMPLETED },
                    partial = list.count { it.state == RunState.PARTIAL },
                    missed = list.count { it.state == RunState.SKIPPED || it.state == RunState.ABANDONED },
                )
            }.sortedWith(compareByDescending<RoutineStats> { it.runs }.thenBy { it.title })

    fun reviews(reviews: List<DayReviewRecord>): ReviewStats {
        val ratings = reviews.mapNotNull { it.rating }
        return ReviewStats(
            closedDays = reviews.count { it.closed },
            skippedDays = reviews.count { !it.closed },
            averageRatingTenths = if (ratings.isEmpty()) null else ratings.sum() * TENTHS / ratings.size,
        )
    }

    fun goals(period: Period, data: AnalyticsData): GoalStats {
        val events = data.goalEvents.filter { it.day in period }
        return GoalStats(
            active = data.activeGoals,
            completed = events.filter { it.type == GoalEventType.COMPLETED }.map { it.title }.distinct(),
            abandoned = events.count { it.type == GoalEventType.ABANDONED },
            resized = events.count { it.type == GoalEventType.RESIZED },
            paused = events.count { it.type == GoalEventType.PAUSED },
            milestones = data.milestones.filter { it.day in period },
        )
    }

    /** Lower median for even sizes, so it is always a value that really happened. */
    fun median(values: List<Long>): Long {
        if (values.isEmpty()) return 0
        val sorted = values.sorted()
        return sorted[(sorted.size - 1) / 2]
    }
}
