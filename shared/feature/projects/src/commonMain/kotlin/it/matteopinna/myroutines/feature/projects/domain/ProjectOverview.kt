package it.matteopinna.myroutines.feature.projects.domain

import it.matteopinna.myroutines.feature.tasks.domain.Project
import it.matteopinna.myroutines.feature.tasks.domain.Task
import it.matteopinna.myroutines.feature.tasks.domain.TaskState
import it.matteopinna.myroutines.feature.tasks.domain.TaskView
import kotlinx.datetime.LocalDate
import kotlinx.datetime.daysUntil

/** Time written in the Activity Ledger on the tasks of a project (and their subtasks). */
data class ProjectTime(
    val totalMinutes: Int,
    val recentMinutes: Int,
) {
    companion object {
        val NONE = ProjectTime(0, 0)
    }
}

/** How a project stands against its dates (spec §3 Projects "overview"); the reasons say why. */
enum class ProjectHealth { CLOSED, DONE, NO_DEADLINE, ON_TRACK, AT_RISK, LATE }

enum class HealthReason {
    /** The project deadline has passed and tasks are still open. */
    PROJECT_PAST_DUE,

    /** Some open tasks are past their own deadline. */
    TASKS_OVERDUE,

    /** An open task is due after the project deadline. */
    TASK_AFTER_DEADLINE,

    /** Less is done than the time elapsed between start and deadline suggests. */
    BEHIND_SCHEDULE,
}

data class ProjectOverview(
    val health: ProjectHealth,
    val reasons: List<HealthReason>,
    val open: Int,
    val done: Int,
    val overdue: Int,
    /** Waiting on someone, delegated, marked blocked or held back by a prerequisite. */
    val stalled: Int,
    /** Estimate of the open tasks that have one, and how many have none. */
    val remainingMinutes: Int,
    val withoutEstimate: Int,
    val nextDeadlines: List<Task>,
    /** The first task that can be done now, the one to start from. */
    val nextAction: Task?,
    /** Days to the project deadline; negative once past; null without a deadline. */
    val daysToDue: Int?,
)

private const val DEADLINES_SHOWN = 3
private const val BEHIND_MARGIN = 0.15f

/**
 * Summary of a project from its top-level tasks, cancelled and archived ones left out like in the
 * project's progress. Pure: the same tasks and day always give the same overview.
 */
fun projectOverview(project: Project, tasks: List<Task>, today: LocalDate): ProjectOverview {
    val counted = tasks.filter { it.state != TaskState.CANCELLED && it.state != TaskState.ARCHIVED }
    val open = counted.filter { it.state.isOpen }
    val done = counted.count { it.state == TaskState.COMPLETED }
    val overdue = open.filter { it.dueDate?.let { due -> due < today } == true }
    val daysToDue = project.dueDate?.let { today.daysUntil(it) }
    val reasons = healthReasons(project, open, overdue.size, done, counted.size, today)
    val health =
        when {
            !project.state.isOpen -> ProjectHealth.CLOSED
            open.isEmpty() && done > 0 -> ProjectHealth.DONE
            HealthReason.PROJECT_PAST_DUE in reasons -> ProjectHealth.LATE
            reasons.isNotEmpty() -> ProjectHealth.AT_RISK
            project.dueDate == null -> ProjectHealth.NO_DEADLINE
            else -> ProjectHealth.ON_TRACK
        }
    return ProjectOverview(
        health = health,
        reasons = if (health == ProjectHealth.AT_RISK || health == ProjectHealth.LATE) reasons else emptyList(),
        open = open.size,
        done = done,
        overdue = overdue.size,
        stalled = open.count { it.isBlocked || it.state in STALLED },
        remainingMinutes = open.sumOf { it.remainingMinutes ?: 0 },
        withoutEstimate = open.count { it.remainingMinutes == null },
        nextDeadlines =
            open
                .filter { it.dueDate != null }
                .sortedWith(compareBy<Task> { it.dueDate }.thenByDescending { it.priority.level })
                .take(DEADLINES_SHOWN),
        nextAction =
            open
                .filter { TaskView.READY.includes(it) }
                .sortedWith(
                    compareByDescending<Task> { it.asap }
                        .thenBy { it.dueDate ?: LocalDate.fromEpochDays(Int.MAX_VALUE / 2) }
                        .thenByDescending { it.priority.level },
                ).firstOrNull(),
        daysToDue = daysToDue,
    )
}

private val STALLED = setOf(TaskState.WAITING, TaskState.DELEGATED, TaskState.BLOCKED)

private fun healthReasons(
    project: Project,
    open: List<Task>,
    overdue: Int,
    done: Int,
    total: Int,
    today: LocalDate,
): List<HealthReason> {
    if (!project.state.isOpen || open.isEmpty()) return emptyList()
    val due = project.dueDate
    return buildList {
        if (due != null && today > due) add(HealthReason.PROJECT_PAST_DUE)
        if (overdue > 0) add(HealthReason.TASKS_OVERDUE)
        if (due != null && open.any { it.dueDate?.let { d -> d > due } == true }) add(HealthReason.TASK_AFTER_DEADLINE)
        val start = project.startDate
        val running = due != null && start != null && due > start && today in start..due
        if (running && total > 0) {
            val elapsed = start.daysUntil(today).toFloat() / start.daysUntil(due)
            if (done.toFloat() / total + BEHIND_MARGIN < elapsed) add(HealthReason.BEHIND_SCHEDULE)
        }
    }
}
