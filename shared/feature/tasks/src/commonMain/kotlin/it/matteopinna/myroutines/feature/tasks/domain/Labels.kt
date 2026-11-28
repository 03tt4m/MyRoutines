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
    /** The project this one sits inside; null at the top level (nested projects are optional). */
    val parentId: String? = null,
    /** Read-only here: tags change with [LabelRepository.setProjectTags]. */
    val tags: List<Label> = emptyList(),
) {
    fun validate(): AppError.Validation? =
        when {
            name.isBlank() -> {
                AppError.Validation("name", "Name is empty", AppError.Validation.Reason.MISSING_TEXT)
            }

            startDate != null && dueDate != null && dueDate < startDate -> {
                AppError.Validation(
                    "dueDate",
                    "Due before start",
                    AppError.Validation.Reason.END_BEFORE_START,
                )
            }

            else -> {
                null
            }
        }
}
