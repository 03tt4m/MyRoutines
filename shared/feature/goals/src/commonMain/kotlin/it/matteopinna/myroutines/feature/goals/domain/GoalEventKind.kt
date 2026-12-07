package it.matteopinna.myroutines.feature.goals.domain

import kotlinx.datetime.LocalDate
import kotlin.time.Instant

/** With a [threshold] the milestone is reached by progress; without, it is ticked by hand. */
data class Milestone(
    val id: String,
    val goalId: String,
    val title: String,
    val threshold: Double? = null,
    val dueDate: LocalDate? = null,
    val reachedAt: Instant? = null,
    /** The milestone that has to be reached before this one counts (ADR 0037). */
    val afterId: String? = null,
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
