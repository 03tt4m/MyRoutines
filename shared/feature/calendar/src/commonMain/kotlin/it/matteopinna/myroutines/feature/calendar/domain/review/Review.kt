package it.matteopinna.myroutines.feature.calendar.domain.review

import it.matteopinna.myroutines.feature.calendar.domain.planner.PlanTier
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus

enum class ReviewKind {
    DAY,
    WEEK,
}

enum class ReviewState {
    DONE,
    SKIPPED,
}

/** A daily review or a weekly plan, saved when the user closes or skips it. */
data class PlanReview(
    val kind: ReviewKind,
    val periodStart: LocalDate,
    val state: ReviewState,
    val rating: Int? = null,
    val note: String = "",
) {
    companion object {
        const val MIN_RATING = 1
        const val MAX_RATING = 5
    }
}

/** A task the review looks at. [trackedMinutes] is all the ledger time it has, on any day. */
data class ReviewTask(
    val id: String,
    val title: String,
    val done: Boolean,
    val completedOnDay: Boolean,
    val plannedDate: LocalDate?,
    val dueDate: LocalDate?,
    val estimateMinutes: Int?,
    val trackedMinutes: Int,
    val tier: PlanTier,
    val hasPlannerBlock: Boolean,
)

/** One Activity Ledger entry of the day. */
data class LoggedActivity(
    val title: String,
    val taskId: String?,
    val routineId: String?,
    val minutes: Int,
    val interruptions: Int,
    val focus: Boolean,
)

data class EstimateCheck(
    val title: String,
    val estimateMinutes: Int,
    val actualMinutes: Int,
)

/** What happened on a day against what was planned (spec §7 "Daily review"). */
data class DaySummary(
    val planned: List<ReviewTask>,
    val unplannedDone: List<ReviewTask>,
    val missed: List<ReviewTask>,
    val spontaneous: List<LoggedActivity>,
    val plannedMinutes: Int,
    val trackedMinutes: Int,
    val focusMinutes: Int,
    val interruptions: Int,
    val routinesDone: Int,
    val routinesExpected: Int,
    val estimates: List<EstimateCheck>,
) {
    val plannedDone: Int get() = planned.count { it.done }

    /** Tracked time against the Planner's blocks, in per cent; null without blocks. */
    val realismPercent: Int? get() = if (plannedMinutes > 0) trackedMinutes * 100 / plannedMinutes else null

    /** Total actual time against the total estimate of finished tasks, in per cent. */
    val estimatePercent: Int?
        get() {
            val estimated = estimates.sumOf { it.estimateMinutes }
            return if (estimated > 0) estimates.sumOf { it.actualMinutes } * 100 / estimated else null
        }

    val isEmpty: Boolean
        get() = planned.isEmpty() && unplannedDone.isEmpty() && spontaneous.isEmpty() && routinesExpected == 0
}

object DayReview {
    /**
     * A task counts as planned when it had a Planner block or was planned for the day; it is missed when it
     * was planned or due that day and is still open. Ledger time on a planned task is not spontaneous.
     */
    fun summarize(
        day: LocalDate,
        tasks: List<ReviewTask>,
        activity: List<LoggedActivity>,
        plannedMinutes: Int,
        routinesDone: Int,
        routinesExpected: Int,
    ): DaySummary {
        val planned = tasks.filter { it.hasPlannerBlock || it.plannedDate == day }
        val plannedIds = planned.mapTo(mutableSetOf()) { it.id }
        val missed = tasks.filter { !it.done && (it.id in plannedIds || it.dueDate == day) }
        return DaySummary(
            planned = planned.sortedWith(compareBy({ !it.done }, { it.title })),
            unplannedDone = tasks.filter { it.completedOnDay && it.id !in plannedIds }.sortedBy { it.title },
            missed = missed.sortedWith(compareBy({ it.tier.ordinal }, { it.title })),
            spontaneous = activity.filter { it.routineId == null && (it.taskId == null || it.taskId !in plannedIds) },
            plannedMinutes = plannedMinutes,
            trackedMinutes = activity.sumOf { it.minutes },
            focusMinutes = activity.filter { it.focus }.sumOf { it.minutes },
            interruptions = activity.sumOf { it.interruptions },
            routinesDone = routinesDone,
            routinesExpected = routinesExpected,
            estimates =
                tasks
                    .filter { it.completedOnDay && it.estimateMinutes != null && it.trackedMinutes > 0 }
                    .map { EstimateCheck(it.title, it.estimateMinutes ?: 0, it.trackedMinutes) },
        )
    }
}

/** Monday of the week that holds [day]. */
fun LocalDate.weekStart(): LocalDate = minus(dayOfWeek.ordinal - DayOfWeek.MONDAY.ordinal, DateTimeUnit.DAY)
