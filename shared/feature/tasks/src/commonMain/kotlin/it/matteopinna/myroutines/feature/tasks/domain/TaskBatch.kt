package it.matteopinna.myroutines.feature.tasks.domain

import kotlinx.datetime.LocalDate

/** One change applied to every selected task (spec §11 multi-select and batch). */
sealed interface BatchAction {
    data object Complete : BatchAction

    data object Reopen : BatchAction

    data object Delete : BatchAction

    data class SetPriority(
        val priority: Priority,
    ) : BatchAction

    /** A null date clears the due date. */
    data class SetDueDate(
        val date: LocalDate?,
    ) : BatchAction

    /** A null project takes the tasks out of their project. */
    data class MoveToProject(
        val projectId: String?,
    ) : BatchAction

    data class SetTier(
        val tier: Tier,
    ) : BatchAction
}

/** What a batch would do: [affected] change, [unchanged] already match and are left alone. */
data class BatchPreview(
    val action: BatchAction,
    val affected: List<Task>,
    val unchanged: List<Task>,
) {
    val isNoOp: Boolean get() = affected.isEmpty()
}

fun previewBatch(action: BatchAction, tasks: List<Task>): BatchPreview {
    val (affected, unchanged) = tasks.partition { action.changes(it) }
    return BatchPreview(action, affected, unchanged)
}

private fun BatchAction.changes(task: Task): Boolean =
    when (this) {
        BatchAction.Complete -> !task.isCompleted
        BatchAction.Reopen -> task.isCompleted
        BatchAction.Delete -> true
        is BatchAction.SetPriority -> task.priority != priority
        is BatchAction.SetDueDate -> task.dueDate != date
        is BatchAction.MoveToProject -> task.projectId != projectId
        is BatchAction.SetTier -> task.tier != tier
    }

/** The details a task gets from a field action, or null for actions that change state or delete. */
internal fun BatchAction.applyTo(task: Task): TaskDetails? {
    val details = task.details()
    return when (this) {
        is BatchAction.SetPriority -> details.copy(priority = priority)
        is BatchAction.SetDueDate -> details.copy(dueDate = date)
        is BatchAction.MoveToProject -> details.copy(projectId = projectId)
        is BatchAction.SetTier -> details.copy(tier = tier)
        BatchAction.Complete, BatchAction.Reopen, BatchAction.Delete -> null
    }
}
