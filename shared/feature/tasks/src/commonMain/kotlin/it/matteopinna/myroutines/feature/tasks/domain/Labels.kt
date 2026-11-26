package it.matteopinna.myroutines.feature.tasks.domain

import it.matteopinna.myroutines.core.error.AppError
import kotlinx.datetime.LocalDate

/** A category or a tag. [color] is an index in the shared chart palette. */
data class Label(
    val id: String,
    val name: String,
    val color: Int,
)

enum class ProjectState {
    ACTIVE,
    ON_HOLD,
    COMPLETED,
    CANCELLED,
    ARCHIVED,
    ;

    val isOpen: Boolean get() = this == ACTIVE || this == ON_HOLD

    companion object {
        fun fromStorage(value: String): ProjectState = entries.firstOrNull { it.name == value } ?: ACTIVE
    }
}

/** Spec §3 Projects: a light container of tasks. */
data class Project(
    val id: String,
    val name: String,
    val objective: String = "",
    val notes: String = "",
    val state: ProjectState = ProjectState.ACTIVE,
    val priority: Priority = Priority.NONE,
    val startDate: LocalDate? = null,
    val dueDate: LocalDate? = null,
    val categoryId: String? = null,
    val color: Int = 0,
    /** Top-level tasks of the project, cancelled ones excluded. */
    val progress: Progress = Progress.NONE,
) {
    fun validate(): AppError.Validation? =
        when {
            name.isBlank() -> {
                AppError.Validation("name", "Name is empty")
            }

            startDate != null && dueDate != null && dueDate < startDate -> {
                AppError.Validation(
                    "dueDate",
                    "Due before start",
                )
            }

            else -> {
                null
            }
        }
}
