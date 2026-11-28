package it.matteopinna.myroutines.feature.tasks.domain

import kotlinx.datetime.LocalDate

/**
 * How the Tasks list and board split the tasks (spec §3 Views: By Project, Priority, Duration, Kanban).
 * [DATE] keeps the usual sections (overdue, today, ASAP...).
 */
enum class TaskGrouping {
    DATE,
    PRIORITY,
    PROJECT,
    DURATION,
    STATE,
    CUSTOM_FIELD,
    ;

    /** Whether a task can be moved to another group by changing one field (board "Sposta in"). */
    val movable: Boolean get() = this == PRIORITY || this == PROJECT || this == STATE

    companion object {
        fun fromStorage(value: String?): TaskGrouping = entries.firstOrNull { it.name == value } ?: DATE
    }
}

/** List, Kanban board or timeline: the same groups, in rows, in columns or along the days. */
enum class TaskLayout {
    LIST,
    BOARD,
    TIMELINE,
    ;

    companion object {
        fun fromStorage(value: String?): TaskLayout = entries.firstOrNull { it.name == value } ?: LIST
    }
}

/** Estimate buckets of the Duration grouping; tasks without an estimate go to [NONE]. */
enum class DurationBucket {
    QUICK,
    SHORT,
    LONG,
    NONE,
    ;

    companion object {
        const val QUICK_MAX_MINUTES = 15
        const val SHORT_MAX_MINUTES = 60

        fun of(minutes: Int?): DurationBucket =
            when {
                minutes == null || minutes <= 0 -> NONE
                minutes <= QUICK_MAX_MINUTES -> QUICK
                minutes <= SHORT_MAX_MINUTES -> SHORT
                else -> LONG
            }
    }
}

/** What a group stands for; the UI turns it into a title. */
sealed interface GroupKey {
    data class Date(
        val section: TaskSection,
    ) : GroupKey

    data class ByPriority(
        val priority: Priority,
    ) : GroupKey

    /** A null id is "Nessun progetto". */
    data class ByProject(
        val projectId: String?,
    ) : GroupKey

    data class ByDuration(
        val bucket: DurationBucket,
    ) : GroupKey

    data class ByState(
        val state: TaskState,
    ) : GroupKey

    data class ByCustomField(
        val fieldId: String,
        val value: String?,
    ) : GroupKey

    /** Completed, cancelled and archived tasks when the grouping is not by date or state. */
    data object Closed : GroupKey
}

data class TaskGroup(
    val key: GroupKey,
    val tasks: List<Task>,
)

data class CustomFieldGrouping(
    val fieldId: String,
    val valuesByTask: Map<String, String>,
    val valueOrder: List<String>,
)

/**
 * Splits [tasks] by [grouping], keeping only groups with something in them. Open tasks are ordered as in
 * the date sections (priority, nearest date, oldest first); closed ones by completion, newest first.
 * [projectOrder] gives the project groups their order; a task of an unknown project counts as without one.
 */
fun groupTasksBy(
    tasks: List<Task>,
    today: LocalDate,
    grouping: TaskGrouping,
    projectOrder: List<String> = emptyList(),
    customFieldGrouping: CustomFieldGrouping? = null,
): List<TaskGroup> {
    if (grouping == TaskGrouping.CUSTOM_FIELD && customFieldGrouping == null) {
        return groupTasks(tasks, today).map { (section, list) -> TaskGroup(GroupKey.Date(section), list) }
    }
    if (grouping == TaskGrouping.DATE) {
        return groupTasks(tasks, today).map { (section, list) -> TaskGroup(GroupKey.Date(section), list) }
    }
    val known = projectOrder.toSet()
    val grouped =
        tasks.groupBy { task ->
            when {
                grouping == TaskGrouping.STATE -> {
                    GroupKey.ByState(task.state)
                }

                !task.state.isOpen -> {
                    GroupKey.Closed
                }

                grouping == TaskGrouping.PRIORITY -> {
                    GroupKey.ByPriority(task.priority)
                }

                grouping == TaskGrouping.PROJECT -> {
                    GroupKey.ByProject(task.projectId?.takeIf { it in known })
                }

                grouping == TaskGrouping.CUSTOM_FIELD -> {
                    val selected = checkNotNull(customFieldGrouping)
                    GroupKey.ByCustomField(selected.fieldId, selected.valuesByTask[task.id])
                }

                else -> {
                    GroupKey.ByDuration(DurationBucket.of(task.estimateMinutes))
                }
            }
        }
    return groupOrder(grouping, projectOrder, customFieldGrouping).mapNotNull { key ->
        grouped[key]?.let { list -> TaskGroup(key, list.sortedWith(if (key.isClosed) CLOSED_ORDER else OPEN_ORDER)) }
    }
}

/** Every group [grouping] can have, in display order: the column order and the targets of a move. */
fun groupOrder(
    grouping: TaskGrouping,
    projectOrder: List<String> = emptyList(),
    customFieldGrouping: CustomFieldGrouping? = null,
): List<GroupKey> =
    when (grouping) {
        TaskGrouping.DATE -> {
            TaskSection.entries.map { GroupKey.Date(it) }
        }

        TaskGrouping.PRIORITY -> {
            Priority.entries.reversed().map { GroupKey.ByPriority(it) } + GroupKey.Closed
        }

        TaskGrouping.PROJECT -> {
            (projectOrder + null).map { GroupKey.ByProject(it) } + GroupKey.Closed
        }

        TaskGrouping.DURATION -> {
            DurationBucket.entries.map { GroupKey.ByDuration(it) } + GroupKey.Closed
        }

        TaskGrouping.STATE -> {
            TaskState.entries.map { GroupKey.ByState(it) }
        }

        TaskGrouping.CUSTOM_FIELD -> {
            customFieldGrouping?.let { selected ->
                val orderedValues = (selected.valueOrder + selected.valuesByTask.values).distinct()
                orderedValues.map { GroupKey.ByCustomField(selected.fieldId, it) } +
                    GroupKey.ByCustomField(selected.fieldId, null) +
                    GroupKey.Closed
            } ?: emptyList()
        }
    }

/** Where a task can be moved on the board: every other group of a movable grouping, none otherwise. */
fun moveTargets(task: Task, grouping: TaskGrouping, projectOrder: List<String> = emptyList()): List<GroupKey> =
    if (!grouping.movable) emptyList() else groupOrder(grouping, projectOrder).filterNot { it.contains(task) }

/** The task already belongs to this group, so moving it here changes nothing. */
fun GroupKey.contains(task: Task): Boolean =
    when (this) {
        // Date sections depend on today: never a move target, so never "already there".
        is GroupKey.Date -> false

        is GroupKey.ByDuration -> task.state.isOpen && DurationBucket.of(task.estimateMinutes) == bucket

        is GroupKey.ByPriority -> task.state.isOpen && task.priority == priority

        is GroupKey.ByProject -> task.state.isOpen && task.projectId == projectId

        is GroupKey.ByState -> task.state == state

        is GroupKey.ByCustomField -> false

        GroupKey.Closed -> !task.state.isOpen
    }

private val GroupKey.isClosed: Boolean
    get() = this == GroupKey.Closed || (this is GroupKey.ByState && !state.isOpen)

private val FAR_FUTURE = LocalDate(9999, 12, 31)

private val OPEN_ORDER: Comparator<Task> =
    compareByDescending<Task> { it.priority.level }
        .thenBy { it.dueDate ?: it.plannedDate ?: FAR_FUTURE }
        .thenBy { it.createdAt }

private val CLOSED_ORDER: Comparator<Task> = compareByDescending { it.completedAt }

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
