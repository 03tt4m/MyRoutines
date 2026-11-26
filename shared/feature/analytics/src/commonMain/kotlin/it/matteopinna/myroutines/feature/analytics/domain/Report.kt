package it.matteopinna.myroutines.feature.analytics.domain

import kotlinx.datetime.LocalDate

/**
 * Version of the metric definitions below (spec §10 "Metric versioning"). Raise it when a metric changes
 * meaning, and say how in the CHANGELOG, so old and new numbers are not compared as if they were the same.
 */
const val METRICS_VERSION = 1

/** The headline numbers of a period. */
data class Totals(
    val trackedMs: Long = 0,
    val focusMs: Long = 0,
    val sessions: Int = 0,
    val activeDays: Int = 0,
    val tasksDone: Int = 0,
    val interruptions: Int = 0,
    /** Mean and median of the tracked time per elapsed day, days without activity included. */
    val dailyMeanMs: Long = 0,
    val dailyMedianMs: Long = 0,
)

enum class Granularity {
    HOUR,
    DAY,
    WEEK,
    MONTH,
}

/** One bar of the timeline: an hour, a day, a week (from its Monday) or a month (from its first day). */
data class TimeBucket(
    val start: LocalDate,
    val hour: Int?,
    val trackedMs: Long,
    val focusMs: Long,
)

data class Timeline(
    val granularity: Granularity,
    val buckets: List<TimeBucket>,
) {
    val maxMs: Long get() = buckets.maxOfOrNull { it.trackedMs } ?: 0
}

/** Tracked time by weekday (rows, Monday first) and hour of day (columns). */
data class Heatmap(
    val cells: List<List<Long>>,
) {
    val maxMs: Long get() = cells.maxOf { row -> row.max() }

    companion object {
        const val DAYS = 7
        const val HOURS = 24
    }
}

data class CauseCount(
    val cause: InterruptionCause,
    val count: Int,
    val durationMs: Long,
)

data class FocusStats(
    val focusMs: Long,
    val sessions: Int,
    val medianSessionMs: Long,
    val longestSessionMs: Long,
    val interruptions: Int,
    /** Interruptions per hour of Focus, times 10 to keep one decimal without floating point in the UI. */
    val interruptionsPerHourTenths: Int?,
    val causes: List<CauseCount>,
    val outcomes: Map<ActivityOutcome, Int>,
    val focusByHour: List<Long>,
)

data class EstimateGap(
    val title: String,
    val estimateMinutes: Int,
    val actualMinutes: Int,
)

/** Planned against actual (spec §10): Planner blocks, planned tasks and estimates. */
data class PlanStats(
    val plannedMs: Long,
    val trackedOnPlannedDaysMs: Long,
    val plannedDays: Int,
    val plannedTasks: Int,
    val plannedTasksDone: Int,
    val missedTasks: Int,
    val lateTasks: Int,
    val estimatedTasks: Int,
    /** Median of actual time over estimate, in per cent: 100 is spot on, above means underestimated. */
    val estimateMedianPercent: Int?,
    val overruns: List<EstimateGap>,
) {
    val realismPercent: Int? get() = if (plannedMs > 0) (trackedOnPlannedDaysMs * 100 / plannedMs).toInt() else null
}

data class RoutineStats(
    val routineId: String,
    val title: String,
    val runs: Int,
    val completed: Int,
    val partial: Int,
    val missed: Int,
) {
    val completionPercent: Int get() = if (runs > 0) completed * 100 / runs else 0
}

data class ReviewStats(
    val closedDays: Int,
    val skippedDays: Int,
    /** Average rating times 10, null without ratings. */
    val averageRatingTenths: Int?,
)

/** Goals in the period, from their history: what closed, what was resized, what was ticked. */
data class GoalStats(
    val active: Int = 0,
    val completed: List<String> = emptyList(),
    val abandoned: Int = 0,
    val resized: Int = 0,
    val paused: Int = 0,
    val milestones: List<MilestoneRecord> = emptyList(),
) {
    val isEmpty: Boolean
        get() = completed.isEmpty() && abandoned == 0 && resized == 0 && paused == 0 && milestones.isEmpty()
}

/** [previous] is the stretch of the period before that [previousTotals] cover (see Statistics.comparable). */
data class Report(
    val period: Period,
    val previous: Period,
    val totals: Totals,
    val previousTotals: Totals,
    val timeline: Timeline,
    val heatmap: Heatmap,
    val focus: FocusStats,
    val plan: PlanStats,
    val routines: List<RoutineStats>,
    val reviews: ReviewStats,
    val insights: List<Insight>,
    val goals: GoalStats = GoalStats(),
) {
    val previousIsPartial: Boolean get() = previous != period.previous()

    val isEmpty: Boolean
        get() =
            totals.sessions == 0 && totals.tasksDone == 0 && plan.plannedTasks == 0 && routines.isEmpty() &&
                goals.isEmpty
}
