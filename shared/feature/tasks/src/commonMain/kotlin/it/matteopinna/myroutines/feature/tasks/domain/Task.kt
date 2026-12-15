package it.matteopinna.myroutines.feature.tasks.domain

import it.matteopinna.myroutines.core.work.Energy
import it.matteopinna.myroutines.core.work.TimeLeft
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
    /** Not to be done before this day (ADR 0022). */
    val earliestDate: LocalDate? = null,
    /** Ledger time and the time left written by hand (ADR 0022). */
    val timeLeft: TimeLeft = TimeLeft(),
    val size: TaskSize = TaskSize.NORMAL,
    /** Minutes after midnight of [plannedDate]: the time the user fixed, never moved by the Planner. */
    val plannedMinute: Int? = null,
    /** Minutes after midnight of [dueDate]. */
    val dueMinute: Int? = null,
    /** The Google commitment the task was made from (ADR 0046). */
    val originEvent: String? = null,
    val canAnticipate: Boolean = false,
    /** Came from Google Tasks and has not been edited in the app yet. */
    val needsReview: Boolean = false,
    /** One occurrence of a series that skips what is not done by the end of the day ("Si salta"). */
    val skipsWhenMissed: Boolean = false,
) {
    /** The minutes to count for the task, from the fixed estimate or the range. */
    val expectedMinutes: Int? get() = expectedMinutes(estimateMinutes, estimateMinMinutes, estimateMaxMinutes)

    /** Minutes still to spend, from the estimate, the ledger and what was written by hand. */
    val remainingMinutes: Int? get() = timeLeft.remaining(expectedMinutes)

    /** The first day the Planner may use: the later of the start and the "not before" day. */
    val availableFrom: LocalDate? get() = listOfNotNull(startDate, earliestDate).maxOrNull()

    /** Open, with a start that is still to come. */
    fun hasNotStarted(today: LocalDate): Boolean = state.isOpen && availableFrom?.let { it > today } == true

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
    val parentId: String? = null,
    val section: String = "",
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
