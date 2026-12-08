package it.matteopinna.myroutines.feature.tasks.presentation.editor

import it.matteopinna.myroutines.feature.tasks.domain.Task
import it.matteopinna.myroutines.feature.tasks.domain.TaskDetails
import it.matteopinna.myroutines.feature.tasks.domain.details
import it.matteopinna.myroutines.feature.tasks.domain.storableOver

/** What the task form holds until "Salva": the fields and the tags. */
data class TaskDraft(
    val details: TaskDetails,
    val tagIds: Set<String>,
) {
    /** False while the title is empty or two fields contradict each other: "Salva" waits. */
    fun canSave(stored: Task): Boolean = details.title.isNotBlank() && details.storableOver(stored) == details
}

fun Task.draft() = TaskDraft(details(), tags.map { it.id }.toSet())
