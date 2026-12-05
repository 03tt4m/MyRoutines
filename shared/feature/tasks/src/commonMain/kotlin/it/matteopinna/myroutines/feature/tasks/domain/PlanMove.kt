package it.matteopinna.myroutines.feature.tasks.domain

import kotlinx.datetime.LocalDate

/** The task already belongs to this group, so moving it here changes nothing. */
fun GroupKey.contains(task: Task): Boolean =
    when (this) {
        // Date sections depend on today: never a move target, so never "already there".
        is GroupKey.Date -> false

        is GroupKey.ByDuration -> task.state.isOpen && DurationBucket.of(task.expectedMinutes) == bucket

        is GroupKey.ByPriority -> task.state.isOpen && task.priority == priority

        is GroupKey.ByProject -> task.state.isOpen && task.projectId == projectId

        is GroupKey.ByState -> task.state == state

        is GroupKey.ByCustomField -> false

        GroupKey.Closed -> !task.state.isOpen
    }

private val FAR_FUTURE = LocalDate(9999, 12, 31)

internal val OPEN_ORDER: Comparator<Task> =
    compareByDescending<Task> { it.priority.level }
        .thenBy { it.dueDate ?: it.plannedDate ?: FAR_FUTURE }
        .thenBy { it.createdAt }

/** The writes that put a task into another group of the board. */
sealed interface TaskMove {
    /** Goes through the usual completion, with its prerequisite check and the next repetition. */
    data object Complete : TaskMove

    data class ToState(
        val state: TaskState,
    ) : TaskMove

    /** New fields; [reopen] when the task comes back from the closed group. */
    data class ToFields(
        val details: TaskDetails,
        val reopen: Boolean,
    ) : TaskMove
}

/** What moving [task] into [target] means, or null when it is already there or the group is derived. */
fun planMove(task: Task, target: GroupKey): TaskMove? {
    if (target.contains(task)) return null
    val reopen = !task.state.isOpen
    return when (target) {
        is GroupKey.Date, is GroupKey.ByDuration -> {
            null
        }

        GroupKey.Closed -> {
            TaskMove.Complete
        }

        is GroupKey.ByState -> {
            if (target.state ==
                TaskState.COMPLETED
            ) {
                TaskMove.Complete
            } else {
                TaskMove.ToState(target.state)
            }
        }

        is GroupKey.ByPriority -> {
            TaskMove.ToFields(task.details().copy(priority = target.priority), reopen)
        }

        is GroupKey.ByProject -> {
            TaskMove.ToFields(task.details().copy(projectId = target.projectId), reopen)
        }

        is GroupKey.ByCustomField -> {
            null
        }
    }
}
