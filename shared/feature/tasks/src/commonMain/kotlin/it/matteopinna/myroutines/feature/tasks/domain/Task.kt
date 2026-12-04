package it.matteopinna.myroutines.feature.tasks.domain

import it.matteopinna.myroutines.core.work.Energy
import it.matteopinna.myroutines.core.work.WorkContext
import it.matteopinna.myroutines.core.work.expectedMinutes
import kotlinx.datetime.LocalDate
import kotlin.time.Instant

data class Task(
    val id: String,
    val parentId: String?,
    val title: String,
    val notes: String,
    val state: TaskState,
    val priority: Priority,
    val asap: Boolean,
    val dueDate: LocalDate?,
    val hardDeadline: Boolean,
    val plannedDate: LocalDate?,
    val estimateMinutes: Int?,
    val createdAt: Instant,
    val completedAt: Instant?,
    val progress: Progress = Progress.NONE,
    val projectId: String? = null,
    val categoryId: String? = null,
    val tags: List<Label> = emptyList(),
    val tier: Tier = Tier.TARGET,
    /** Set when the task is one occurrence of a repeating series. */
    val recurrenceId: String? = null,
    /** The deadline before the first rescheduling, kept for history (spec §3 Overdue). */
    val originalDueDate: LocalDate? = null,
    val openStrict: Int = 0,
    val openRecommended: Int = 0,
    val dependencyOperator: DependencyOperator = DependencyOperator.AND,
    /** Where it can be done and how much energy it takes (spec §3 Context/energy); null when not set. */
    val context: WorkContext? = null,
    val energy: Energy? = null,
    /** The milestone of its project the task counts for (spec §3 Projects); null when none. */
    val milestoneId: String? = null,
    /** Where the task takes place (spec §3 punto 25 Luoghi). */
    val placeId: String? = null,
    /** Where to go after this task (spec §3 punto 25 Luoghi). */
    val nextPlaceId: String? = null,
    /** The Planner does not propose the task before this day (ADR 0019). */
    val startDate: LocalDate? = null,
    /** The day it would best be done, without being a deadline. */
    val preferredDate: LocalDate? = null,
    /** The estimate as a range, used only when [estimateMinutes] is empty. */
    val estimateMinMinutes: Int? = null,
    val estimateMaxMinutes: Int? = null,
    /** Worth doing only if time is left over. */
    val opportunistic: Boolean = false,
    /** 1 (facile) to 5 (difficile); null when not said. */
    val difficulty: Int? = null,
) {
    /** The minutes to count for the task, from the fixed estimate or the range. */
    val expectedMinutes: Int? get() = expectedMinutes(estimateMinutes, estimateMinMinutes, estimateMaxMinutes)

    /** Open, with a start that is still to come. */
    fun hasNotStarted(today: LocalDate): Boolean = state.isOpen && startDate != null && startDate > today

    val isCompleted: Boolean get() = state == TaskState.COMPLETED
    val isRecurring: Boolean get() = recurrenceId != null

    /** A strict prerequisite is still open. */
    val isBlocked: Boolean get() = state.isOpen && openStrict > 0
}

/** Derived from subtasks and checklist together; partial progress never forces completion (spec §3). */
data class Progress(
    val done: Int,
    val total: Int,
) {
    val fraction: Float get() = if (total == 0) 0f else done.toFloat() / total

    operator fun plus(other: Progress) = Progress(done + other.done, total + other.total)

    companion object {
        val NONE = Progress(0, 0)
    }
}

data class ChecklistItem(
    val id: String,
    val taskId: String,
    val title: String,
    val done: Boolean,
)

enum class InboxSource(
    val storedValue: String,
) {
    QUICK_CAPTURE("QUICK_CAPTURE"),
    SHARE_INTENT("SHARE_INTENT"),
    ANDROID_WIDGET("ANDROID_WIDGET"),
    ANDROID_QUICK_SETTINGS("ANDROID_QUICK_SETTINGS"),
    ANDROID_SHORTCUT("ANDROID_SHORTCUT"),
}

data class InboxItem(
    val id: String,
    val rawText: String,
    val createdAt: Instant,
)

/** Editable fields of a task. Null clears the value. */
data class TaskDetails(
    val title: String,
    val notes: String = "",
    val priority: Priority = Priority.NONE,
    val asap: Boolean = false,
    val dueDate: LocalDate? = null,
    val hardDeadline: Boolean = false,
    val plannedDate: LocalDate? = null,
    val estimateMinutes: Int? = null,
    val projectId: String? = null,
    val categoryId: String? = null,
    val tier: Tier = Tier.TARGET,
    val context: WorkContext? = null,
    val energy: Energy? = null,
    /** Kept only when it is a milestone of [projectId]. */
    val milestoneId: String? = null,
    /** Where the task takes place (spec §3 punto 25 Luoghi). */
    val placeId: String? = null,
    /** Where to go after this task (spec §3 punto 25 Luoghi). */
    val nextPlaceId: String? = null,
    /** Not after [dueDate]. */
    val startDate: LocalDate? = null,
    val preferredDate: LocalDate? = null,
    /** The range is read only when [estimateMinutes] is empty; the editor never fills both. */
    val estimateMinMinutes: Int? = null,
    val estimateMaxMinutes: Int? = null,
    val opportunistic: Boolean = false,
    /** From [DIFFICULTY_RANGE]; null when not said. */
    val difficulty: Int? = null,
) {
    val startsAfterDue: Boolean get() = startDate != null && dueDate != null && startDate > dueDate

    val hasInvertedEstimate: Boolean
        get() = estimateMinMinutes != null && estimateMaxMinutes != null && estimateMinMinutes > estimateMaxMinutes
}

val DIFFICULTY_RANGE = 1..5

/** The estimate as a range, starting from the fixed one: the two forms never hold values together. */
fun TaskDetails.asRangeEstimate(): TaskDetails =
    if (estimateMinutes == null) {
        this
    } else {
        copy(estimateMinutes = null, estimateMinMinutes = estimateMinutes.takeIf { it > 0 }, estimateMaxMinutes = null)
    }

/** The range turned into one value, the same the Planner would have used for it. */
fun TaskDetails.asFixedEstimate(): TaskDetails =
    copy(
        estimateMinutes = expectedMinutes(estimateMinutes, estimateMinMinutes, estimateMaxMinutes),
        estimateMinMinutes = null,
        estimateMaxMinutes = null,
    )

/**
 * What can be stored while the user is still typing: a start after the deadline, or a minimum above the
 * maximum, keeps the stored values of those fields, so the other edits are not lost with them.
 */
fun TaskDetails.storableOver(stored: Task): TaskDetails {
    var result = this
    if (result.startsAfterDue) {
        result =
            result.copy(startDate = stored.startDate, dueDate = stored.dueDate, hardDeadline = stored.hardDeadline)
    }
    if (result.hasInvertedEstimate) {
        result =
            result.copy(
                estimateMinutes = stored.estimateMinutes,
                estimateMinMinutes = stored.estimateMinMinutes,
                estimateMaxMinutes = stored.estimateMaxMinutes,
            )
    }
    return result
}

fun Task.details() =
    TaskDetails(
        title,
        notes,
        priority,
        asap,
        dueDate,
        hardDeadline,
        plannedDate,
        estimateMinutes,
        projectId,
        categoryId,
        tier,
        context,
        energy,
        milestoneId,
        placeId,
        nextPlaceId,
        startDate,
        preferredDate,
        estimateMinMinutes,
        estimateMaxMinutes,
        opportunistic,
        difficulty,
    )
