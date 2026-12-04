package it.matteopinna.myroutines.feature.tasks.domain

import it.matteopinna.myroutines.core.work.Energy
import it.matteopinna.myroutines.core.work.WorkContext
import kotlinx.datetime.LocalDate

/**
 * Views of the Tasks list from spec §3 ("Next Actions", "Waiting", "Blocked").
 * They combine with the project and tag filters and keep the usual sections.
 */
enum class TaskView {
    /** Every task, completed ones included. */
    ALL,

    /** Open tasks that can be done now: no open strict prerequisite, not waiting on someone, not paused. */
    READY,

    /** Waiting on someone or something, or handed to someone else. */
    WAITING,

    /** Marked as blocked, or held back by an open strict prerequisite. */
    BLOCKED,
    ;

    fun includes(task: Task): Boolean =
        when (this) {
            ALL -> true
            READY -> task.state.isOpen && !task.isBlocked && task.state !in NOT_READY
            WAITING -> task.state == TaskState.WAITING || task.state == TaskState.DELEGATED
            BLOCKED -> task.state == TaskState.BLOCKED || task.isBlocked
        }

    private companion object {
        val NOT_READY = setOf(TaskState.WAITING, TaskState.DELEGATED, TaskState.BLOCKED, TaskState.SUSPENDED)
    }
}

/**
 * Spec §3 "Context" and "Energy" views: narrows any view to the tasks for one place and one energy level.
 * A task without the value never matches a set filter.
 */
data class FitFilter(
    val context: WorkContext? = null,
    val energy: Energy? = null,
) {
    val isActive: Boolean get() = context != null || energy != null

    fun includes(task: Task): Boolean =
        (context == null || task.context == context) && (energy == null || task.energy == energy)

    /** Drops a value no task has any more, so the list never stays empty because of a stale chip. */
    fun validFor(tasks: List<Task>): FitFilter =
        FitFilter(
            context = context?.takeIf { value -> tasks.any { it.context == value } },
            energy = energy?.takeIf { value -> tasks.any { it.energy == value } },
        )
}

/** Narrows any view by schedule and effort (ADR 0019); the set filters combine with AND. */
data class ScheduleFilter(
    val opportunisticOnly: Boolean = false,
    val notStartedOnly: Boolean = false,
    val difficulty: Int? = null,
) {
    val isActive: Boolean get() = opportunisticOnly || notStartedOnly || difficulty != null

    fun includes(task: Task, today: LocalDate): Boolean =
        (!opportunisticOnly || task.opportunistic) &&
            (!notStartedOnly || task.hasNotStarted(today)) &&
            (difficulty == null || task.difficulty == difficulty)

    /** Drops a filter no task satisfies any more, as [FitFilter.validFor]. */
    fun validFor(tasks: List<Task>, today: LocalDate): ScheduleFilter =
        ScheduleFilter(
            opportunisticOnly = opportunisticOnly && tasks.any { it.opportunistic },
            notStartedOnly = notStartedOnly && tasks.any { it.hasNotStarted(today) },
            difficulty = difficulty?.takeIf { value -> tasks.any { it.difficulty == value } },
        )
}

/** Equality filters for custom task fields; multiple selected fields combine with AND. */
data class CustomFieldFilters(
    val selected: Map<String, String> = emptyMap(),
) {
    val isActive: Boolean get() = selected.isNotEmpty()

    fun includes(values: Map<String, String>): Boolean = selected.all { (fieldId, value) -> values[fieldId] == value }

    /** Drops filters whose field or selected value no longer exists. */
    fun validFor(available: Map<String, Set<String>>): CustomFieldFilters =
        copy(selected = selected.filter { (fieldId, value) -> value in available[fieldId].orEmpty() })

    fun select(
        fieldId: String,
        value: String?,
    ): CustomFieldFilters =
        copy(
            selected =
                if (value == null) {
                    selected - fieldId
                } else {
                    selected + (fieldId to value)
                },
        )
}
