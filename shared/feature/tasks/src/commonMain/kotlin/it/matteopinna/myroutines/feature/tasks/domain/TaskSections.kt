package it.matteopinna.myroutines.feature.tasks.domain

import kotlinx.datetime.LocalDate

/**
 * Groups tasks for the Tasks list. A task appears once, in the first section that applies:
 * to review beats the dates, overdue beats today, today beats ASAP. Within a section: priority first, then the
 * nearest date. With [review] off, tasks to review stay where their dates put them.
 */
fun groupTasks(tasks: List<Task>, today: LocalDate, review: Boolean = true): Map<TaskSection, List<Task>> {
    val grouped = tasks.groupBy { sectionOf(it, today, review) }
    // LinkedHashMap keeps the sections in display order.
    return TaskSection.entries
        .mapNotNull { section -> grouped[section]?.let { section to it.sortedWith(comparatorFor(section)) } }
        .toMap()
}

private val ON_HOLD_STATES =
    setOf(TaskState.WAITING, TaskState.BLOCKED, TaskState.DELEGATED, TaskState.SUSPENDED)

fun sectionOf(task: Task, today: LocalDate, review: Boolean = true): TaskSection =
    closedSection(task.state)
        ?: TaskSection.TO_REVIEW.takeIf { review && task.needsReview }
        ?: openSection(task, today)

private fun closedSection(state: TaskState): TaskSection? =
    when (state) {
        TaskState.COMPLETED -> TaskSection.COMPLETED
        TaskState.CANCELLED -> TaskSection.CANCELLED
        TaskState.ARCHIVED -> TaskSection.ARCHIVED
        else -> null
    }

private fun openSection(task: Task, today: LocalDate): TaskSection {
    val due = task.dueDate
    val planned = task.plannedDate
    // Waiting, blocked, delegated and suspended tasks sit apart, unless they are already due: those stay in sight.
    val onHold = task.state in ON_HOLD_STATES && (due == null || due > today)
    return when {
        onHold -> TaskSection.ON_HOLD
        due != null && due < today -> TaskSection.OVERDUE
        due == today || planned == today || (planned != null && planned < today) -> TaskSection.TODAY
        task.asap -> TaskSection.ASAP
        due != null || planned != null -> TaskSection.UPCOMING
        else -> TaskSection.NO_DATE
    }
}

/** Which part of today a narrow view shows (the Today widget can be set to one of them). */
enum class AgendaFilter(
    val sections: Set<TaskSection>,
) {
    ALL(setOf(TaskSection.OVERDUE, TaskSection.TODAY, TaskSection.ASAP)),
    OVERDUE_ONLY(setOf(TaskSection.OVERDUE)),
    WITHOUT_OVERDUE(setOf(TaskSection.TODAY, TaskSection.ASAP)),
}

/** What Today shows: overdue, due or planned today, and ASAP, ordered by urgency. */
fun todayAgenda(tasks: List<Task>, today: LocalDate, filter: AgendaFilter = AgendaFilter.ALL): List<Task> =
    groupTasks(tasks, today, review = false).filterKeys { it in filter.sections }.values.flatten()

private fun comparatorFor(section: TaskSection): Comparator<Task> =
    when (section) {
        TaskSection.COMPLETED -> {
            compareByDescending { it.completedAt }
        }

        else -> {
            compareByDescending<Task> { it.priority.level }
                .thenBy { it.dueDate ?: it.plannedDate ?: FAR_FUTURE }
                .thenBy { it.createdAt }
        }
    }

private val FAR_FUTURE = LocalDate(9999, 12, 31)
