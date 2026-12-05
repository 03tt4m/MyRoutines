package it.matteopinna.myroutines.feature.tasks.domain

import kotlinx.datetime.LocalDate
import kotlin.time.Instant

abstract class TaskGroupingFixture {
    internal val today = LocalDate(2026, 11, 28)

    internal fun task(
        id: String,
        priority: Priority = Priority.NONE,
        state: TaskState = TaskState.TODO,
        project: String? = null,
        estimate: Int? = null,
        completedAt: Long? = null,
    ) = Task(
        id = id,
        parentId = null,
        title = id,
        notes = "",
        state = state,
        priority = priority,
        asap = false,
        dueDate = null,
        hardDeadline = false,
        plannedDate = null,
        estimateMinutes = estimate,
        createdAt = Instant.fromEpochMilliseconds(id.hashCode().toLong()),
        completedAt = completedAt?.let(Instant::fromEpochMilliseconds),
        projectId = project,
    )

    internal fun List<TaskGroup>.ids() = associate { group -> group.key to group.tasks.map { it.id } }
}
