package it.matteopinna.myroutines.feature.tasks.data

import it.matteopinna.myroutines.core.error.AppError
import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.core.error.map
import it.matteopinna.myroutines.feature.tasks.domain.ProjectTemplateContent
import it.matteopinna.myroutines.feature.tasks.domain.TaskTemplateContent
import kotlinx.coroutines.flow.map

/** What a template written from scratch must satisfy, and the blueprint it becomes. */
internal fun TaskTemplateContent.problem(): Outcome.Failure? {
    if (title.isBlank()) {
        return Outcome.Failure(
            AppError.Validation(
                SqlTemplateRepository.FIELD_TITLE,
                "Title is empty",
                AppError.Validation.Reason.MISSING_TEXT,
            ),
        )
    }
    if (estimateMinutes != null && estimateMinutes < 0) {
        return Outcome.Failure(
            AppError.Validation(
                SqlTemplateRepository.FIELD_ESTIMATE,
                "Estimate cannot be negative",
                AppError.Validation.Reason.OUT_OF_RANGE,
            ),
        )
    }
    if (listOfNotNull(dueOffsetDays, plannedOffsetDays).any { it < 0 }) {
        return Outcome.Failure(
            AppError.Validation(
                SqlTemplateRepository.FIELD_DATE_OFFSET,
                "Date offset cannot be negative",
                AppError.Validation.Reason.OUT_OF_RANGE,
            ),
        )
    }
    return null
}

internal fun ProjectTemplateContent.problem(): Outcome.Failure? {
    if (dueOffsetDays != null && dueOffsetDays < 0) {
        return Outcome.Failure(
            AppError.Validation(
                SqlTemplateRepository.FIELD_DATE_OFFSET,
                "Date offset cannot be negative",
                AppError.Validation.Reason.OUT_OF_RANGE,
            ),
        )
    }
    return null
}

internal fun TaskTemplateContent.toBlueprint(): TaskBlueprint =
    TaskBlueprint(
        title = title.trim(),
        notes = notes.trim(),
        priority = priority.level,
        fields = fields,
        asap = asap,
        tier = tier.name,
        estimateMinutes = estimateMinutes,
        context = context?.name,
        energy = energy?.name,
        dueOffset = dueOffsetDays,
        hardDeadline = hardDeadline && dueOffsetDays != null,
        plannedOffset = plannedOffsetDays,
        checklist = checklist.map(String::trim).filter(String::isNotEmpty),
        subtasks = subtasks.map(String::trim).filter(String::isNotEmpty),
    )

internal fun ProjectTemplateContent.toBlueprint(): ProjectBlueprint =
    ProjectBlueprint(
        objective = objective.trim(),
        notes = notes.trim(),
        priority = priority.level,
        fields = fields,
        dueOffset = dueOffsetDays,
        milestones =
            milestones
                .map(String::trim)
                .filter(String::isNotEmpty)
                .map(::MilestoneBlueprint),
        tasks =
            taskTitles
                .map(String::trim)
                .filter(String::isNotEmpty)
                .map(::TaskBlueprint),
    )
