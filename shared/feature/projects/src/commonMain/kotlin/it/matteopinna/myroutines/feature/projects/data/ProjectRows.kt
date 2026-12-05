package it.matteopinna.myroutines.feature.projects.data

import it.matteopinna.myroutines.feature.tasks.domain.Label
import it.matteopinna.myroutines.feature.tasks.domain.Priority
import it.matteopinna.myroutines.feature.tasks.domain.Progress
import it.matteopinna.myroutines.feature.tasks.domain.Project
import it.matteopinna.myroutines.feature.tasks.domain.ProjectState
import kotlinx.datetime.LocalDate
import it.matteopinna.myroutines.database.Project as ProjectRow

internal const val FIELD_PARENT = "parent"

internal fun ProjectRow.toDomain(progress: Progress, tags: List<Label> = emptyList()) =
    Project(
        id = id,
        name = name,
        objective = objective,
        notes = notes,
        state = ProjectState.fromStorage(state),
        priority = Priority.fromLevel(priority),
        startDate = start_date?.let(LocalDate::parse),
        dueDate = due_date?.let(LocalDate::parse),
        categoryId = category_id,
        color = color.toInt(),
        progress = progress,
        parentId = parent_id,
        tags = tags,
    )
