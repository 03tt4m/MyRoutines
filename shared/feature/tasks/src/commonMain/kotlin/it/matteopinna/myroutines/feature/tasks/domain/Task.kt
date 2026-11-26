package it.matteopinna.myroutines.feature.tasks.domain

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
) {
    val isCompleted: Boolean get() = state == TaskState.COMPLETED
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
)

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
    )
