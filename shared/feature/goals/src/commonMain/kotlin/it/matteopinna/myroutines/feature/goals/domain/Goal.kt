package it.matteopinna.myroutines.feature.goals.domain

import it.matteopinna.myroutines.core.error.AppError
import kotlinx.datetime.LocalDate
import kotlin.time.Instant

/** What a goal measures (spec §9). Each kind has its own unit and its own automatic source. */
enum class GoalKind {
    /** Minutes of linked activity in the Ledger. */
    TIME,

    /** Days with linked activity or a linked task completed. */
    FREQUENCY,

    /** Linked tasks completed, plus what is added by hand in the goal's own unit. */
    QUANTITY,

    /** Percent of the linked tasks that are done. */
    COMPLETION,

    /** Days in a row with linked activity, a linked task completed or a day ticked by hand. */
    CONSISTENCY,

    /** A value measured by hand, from [Goal.startValue] to the target, up or down: 80 kg to 75 kg, 40% to 60%. */
    OUTCOME,

    /** How many of its subgoals must be reached: all of them (AND) or at least some (OR). */
    COMPOUND,
    ;

    /** Kinds that only make sense over the whole goal, not restarting every period. */
    val hasPeriod: Boolean get() = this !in setOf(COMPLETION, CONSISTENCY, OUTCOME, COMPOUND)

    /** Kinds whose progress comes from links to tasks, projects, routines, categories or tags. */
    val usesLinks: Boolean get() = this != OUTCOME && this != COMPOUND

    companion object {
        fun fromStorage(value: String): GoalKind = entries.firstOrNull { it.name == value } ?: QUANTITY
    }
}

/** NONE runs from the start date to the deadline (or forever); the others restart every period. */
enum class GoalPeriod {
    NONE,
    DAY,
    WEEK,
    MONTH,
    YEAR,
    ;

    companion object {
        fun fromStorage(value: String): GoalPeriod = entries.firstOrNull { it.name == value } ?: NONE
    }
}

enum class GoalState(
    val isOpen: Boolean,
) {
    ACTIVE(isOpen = true),
    PAUSED(isOpen = true),
    COMPLETED(isOpen = false),
    ABANDONED(isOpen = false),
    ARCHIVED(isOpen = false),
    ;

    companion object {
        fun fromStorage(value: String): GoalState = entries.firstOrNull { it.name == value } ?: ACTIVE
    }
}

/** Minimum and ideal are optional; when present they sit around the target. */
data class Levels(
    val minimum: Double?,
    val target: Double,
    val ideal: Double?,
) {
    fun validate(): AppError.Validation? =
        when {
            target <= 0 -> {
                AppError.Validation("target", "The target must be positive", AppError.Validation.Reason.OUT_OF_RANGE)
            }

            minimum != null && (minimum < 0 || minimum > target) -> {
                AppError.Validation(
                    "minimum",
                    "Minimum above target",
                    AppError.Validation.Reason.OUT_OF_RANGE,
                )
            }

            ideal != null && ideal < target -> {
                AppError.Validation("ideal", "Ideal below target", AppError.Validation.Reason.OUT_OF_RANGE)
            }

            else -> {
                null
            }
        }
}

data class Goal(
    val id: String,
    val title: String,
    val kind: GoalKind,
    val levels: Levels,
    val startDate: LocalDate,
    val period: GoalPeriod = GoalPeriod.NONE,
    val dueDate: LocalDate? = null,
    val unit: String = "",
    val notes: String = "",
    /** The levels chosen at creation, kept when the goal is resized. */
    val original: Levels = levels,
    val state: GoalState = GoalState.ACTIVE,
    val stateReason: String = "",
    val color: Int = 0,
    /** The compound goal this one belongs to; null for a goal on its own. */
    val parentId: String? = null,
    /** Where an [GoalKind.OUTCOME] goal starts from; null for the other kinds. */
    val startValue: Double? = null,
) {
    val isResized: Boolean get() = original != levels

    fun validate(): AppError.Validation? =
        when {
            title.isBlank() -> {
                AppError.Validation("title", "A goal needs a title", AppError.Validation.Reason.MISSING_TEXT)
            }

            dueDate != null && dueDate < startDate -> {
                AppError.Validation("dueDate", "Deadline before start", AppError.Validation.Reason.END_BEFORE_START)
            }

            !kind.hasPeriod && period != GoalPeriod.NONE -> {
                AppError.Validation("period", "This kind has no period", AppError.Validation.Reason.INVALID)
            }

            kind == GoalKind.OUTCOME && (startValue == null || startValue == levels.target) -> {
                AppError.Validation(
                    "startValue",
                    "An outcome needs a start different from the target",
                    AppError.Validation.Reason.INVALID,
                )
            }

            kind == GoalKind.OUTCOME && (levels.minimum != null || levels.ideal != null) -> {
                AppError.Validation("minimum", "Outcome goals have only a target", AppError.Validation.Reason.INVALID)
            }

            kind == GoalKind.COMPOUND && parentId != null -> {
                AppError.Validation("parentId", "Subgoals go one level deep", AppError.Validation.Reason.CYCLE)
            }

            kind == GoalKind.COMPLETION && levels.target > PERCENT -> {
                AppError.Validation("target", "Completion is at most 100%", AppError.Validation.Reason.OUT_OF_RANGE)
            }

            else -> {
                levels.validate()
            }
        }

    companion object {
        const val PERCENT = 100.0
    }
}

enum class LinkType {
    PROJECT,
    TASK,
    ROUTINE,
    CATEGORY,
    TAG,
    ;

    companion object {
        fun fromStorage(value: String): LinkType = entries.firstOrNull { it.name == value } ?: TASK
    }
}

/** [title] is null when the linked item was deleted: the link stays, but feeds nothing new. */
data class GoalLink(
    val id: String,
    val type: LinkType,
    val targetId: String,
    val title: String?,
)

data class LinkOption(
    val type: LinkType,
    val id: String,
    val title: String,
)

/** With a [threshold] the milestone is reached by progress; without, it is ticked by hand. */
data class Milestone(
    val id: String,
    val goalId: String,
    val title: String,
    val threshold: Double? = null,
    val dueDate: LocalDate? = null,
    val reachedAt: Instant? = null,
)

/** Progress added by hand, or a correction (negative too) of the automatic one. */
data class ManualEntry(
    val id: String,
    val goalId: String,
    val day: LocalDate,
    val amount: Double,
    val note: String = "",
)

enum class GoalEventKind {
    RESIZED,
    RESCHEDULED,
    PAUSED,
    RESUMED,
    COMPLETED,
    ABANDONED,
    ARCHIVED,
    REACTIVATED,
    ;

    companion object {
        fun fromStorage(value: String): GoalEventKind = entries.firstOrNull { it.name == value } ?: RESIZED

        /** The event that records a move to [state]; null when nothing changes. */
        fun forState(from: GoalState, to: GoalState): GoalEventKind? =
            when {
                from == to -> null
                to == GoalState.PAUSED -> PAUSED
                to == GoalState.COMPLETED -> COMPLETED
                to == GoalState.ABANDONED -> ABANDONED
                to == GoalState.ARCHIVED -> ARCHIVED
                from == GoalState.PAUSED -> RESUMED
                else -> REACTIVATED
            }
    }
}

/** One step of the goal's history. Levels for RESIZED, deadlines for RESCHEDULED. */
data class GoalEvent(
    val id: String,
    val kind: GoalEventKind,
    val at: Instant,
    val oldLevels: Levels? = null,
    val newLevels: Levels? = null,
    val oldDueDate: LocalDate? = null,
    val newDueDate: LocalDate? = null,
    val reason: String = "",
)

/** What actually happened on linked items, already turned into local days. */
data class GoalFacts(
    val activity: List<LoggedTime> = emptyList(),
    val tasks: List<LinkedTask> = emptyList(),
)

data class LoggedTime(
    val day: LocalDate,
    val minutes: Double,
)

data class LinkedTask(
    val id: String,
    val completedOn: LocalDate?,
)

/** Everything needed to evaluate one goal. */
data class GoalData(
    val goal: Goal,
    val facts: GoalFacts = GoalFacts(),
    val entries: List<ManualEntry> = emptyList(),
    val milestones: List<Milestone> = emptyList(),
    val linkCount: Int = 0,
    /** For a [GoalKind.COMPOUND] goal, its subgoals (deleted ones excluded). */
    val subgoals: List<GoalData> = emptyList(),
)
