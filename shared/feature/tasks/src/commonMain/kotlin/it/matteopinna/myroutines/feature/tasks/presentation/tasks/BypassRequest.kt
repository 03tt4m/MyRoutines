package it.matteopinna.myroutines.feature.tasks.presentation.tasks

import it.matteopinna.myroutines.feature.tasks.domain.Task
import it.matteopinna.myroutines.feature.tasks.domain.TaskCriterion
import it.matteopinna.myroutines.feature.tasks.domain.TaskState

/** Completing a task whose prerequisites are still open: the user confirms, and may say why (spec §3). */
data class BypassRequest(
    val task: Task,
    val strict: Boolean,
    val waitingFor: List<String>,
    /** Completion criteria the task asks for and does not meet yet (ADR 0043). */
    val unmet: Set<TaskCriterion> = emptySet(),
)

/** Completing a task with open subtasks, when the setting is "ask": the user chooses (spec §3). */
data class ParentCompletionRequest(
    val task: Task,
    val reason: String?,
)

/** Changing a task to CANCELLED, SUSPENDED or ARCHIVED: the user may give a reason (spec §3). */
data class StateReasonRequest(
    val task: Task,
    val state: TaskState,
)
