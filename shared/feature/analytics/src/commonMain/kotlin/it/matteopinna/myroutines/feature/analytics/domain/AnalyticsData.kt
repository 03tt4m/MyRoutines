package it.matteopinna.myroutines.feature.analytics.domain

import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime

/** A category or a project as it appears in charts: [color] is the index in the shared chart palette. */
data class Group(
    val id: String,
    val name: String,
    val color: Int,
)

enum class ActivityOutcome {
    COMPLETED,
    PARTIAL,
    INTERRUPTED,
    ABANDONED,
    ;

    companion object {
        fun fromStorage(value: String): ActivityOutcome = entries.firstOrNull { it.name == value } ?: COMPLETED
    }
}

/**
 * One Activity Ledger entry, in local time. [focus] marks time measured by a timer (Focus, Pomodoro,
 * stopwatch); the rest was added by hand or by a routine. [category] is the task's, or else its project's.
 */
data class ActivityRecord(
    val id: String,
    val title: String,
    val start: LocalDateTime,
    val durationMs: Long,
    val focus: Boolean,
    val interruptions: Int,
    val outcome: ActivityOutcome,
    val taskId: String? = null,
    val taskTitle: String? = null,
    val project: Group? = null,
    val category: Group? = null,
    val routineId: String? = null,
    /** What the entry counts for when it has attributions (ADR 0020); empty means the fields above. */
    val shares: List<Share> = emptyList(),
    /** The span the entry covers on the clock, to find overlaps; both zero when unknown. */
    val startMs: Long = 0,
    val endMs: Long = 0,
) {
    /** The entry as the breakdown sees it: one part per share, each with its slice of the duration. */
    fun parts(): List<ActivityRecord> =
        shares.ifEmpty { return listOf(this) }.map {
            copy(
                taskId = it.taskId,
                taskTitle = it.taskTitle,
                project = it.project,
                category = it.category,
                durationMs = it.durationMs,
                shares = emptyList(),
            )
        }
}

/** The part of an entry's time that counts for one item. */
data class Share(
    val durationMs: Long,
    val taskId: String? = null,
    val taskTitle: String? = null,
    val project: Group? = null,
    val category: Group? = null,
)

/** One explained pause of a timer. [durationMs] is null while the pause is still open. */
data class InterruptionRecord(
    val category: InterruptionCause,
    val start: LocalDateTime,
    val durationMs: Long?,
)

/** Same categories as the timer (spec §6 Interruptions). */
enum class InterruptionCause {
    PEOPLE,
    PHONE,
    NOTIFICATIONS,
    PERSONAL,
    OTHER,
    ;

    companion object {
        fun fromStorage(value: String): InterruptionCause = entries.firstOrNull { it.name == value } ?: OTHER
    }
}

/** A task finished in the period, or planned or due in it. [trackedMs] is all its ledger time, on any day. */
data class TaskRecord(
    val id: String,
    val title: String,
    val done: Boolean,
    val completedOn: LocalDate?,
    val plannedDate: LocalDate?,
    val dueDate: LocalDate?,
    val estimateMinutes: Int?,
    val trackedMs: Long,
)

/** Time the Planner reserved in the calendar on a day. */
data class PlannedBlock(
    val day: LocalDate,
    val minutes: Int,
    val taskId: String?,
)

enum class RunState {
    RUNNING,
    PAUSED,
    COMPLETED,
    PARTIAL,
    SKIPPED,
    ABANDONED,
    ;

    val finished: Boolean get() = this != RUNNING && this != PAUSED

    companion object {
        fun fromStorage(value: String): RunState = entries.firstOrNull { it.name == value } ?: ABANDONED
    }
}

data class RoutineRunRecord(
    val routineId: String,
    val title: String,
    val day: LocalDate,
    val state: RunState,
)

data class DayReviewRecord(
    val day: LocalDate,
    val closed: Boolean,
    val rating: Int?,
)

enum class GoalEventType {
    COMPLETED,
    ABANDONED,
    RESIZED,
    PAUSED,
    OTHER,
    ;

    companion object {
        fun fromStorage(value: String): GoalEventType = entries.firstOrNull { it.name == value } ?: OTHER
    }
}

/** Something that happened to a goal (spec §9 history). */
data class GoalEventRecord(
    val goalId: String,
    val title: String,
    val type: GoalEventType,
    val day: LocalDate,
)

/** A milestone ticked by hand. */
data class MilestoneRecord(
    val title: String,
    val goalTitle: String,
    val day: LocalDate,
)

/** Everything Statistics reads for one period. */
data class AnalyticsData(
    val activities: List<ActivityRecord> = emptyList(),
    val interruptions: List<InterruptionRecord> = emptyList(),
    val tasks: List<TaskRecord> = emptyList(),
    val blocks: List<PlannedBlock> = emptyList(),
    val runs: List<RoutineRunRecord> = emptyList(),
    val reviews: List<DayReviewRecord> = emptyList(),
    val goalEvents: List<GoalEventRecord> = emptyList(),
    val milestones: List<MilestoneRecord> = emptyList(),
    val activeGoals: Int = 0,
)
