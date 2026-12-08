package it.matteopinna.myroutines.feature.tasks.domain

import it.matteopinna.myroutines.core.error.AppError
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.daysUntil
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Instant

/** A step of a project (spec §3 Projects "milestones"); its tasks point to it with [Task.milestoneId]. */
data class ProjectMilestone(
    val id: String,
    val projectId: String,
    val title: String,
    val notes: String = "",
    val dueDate: LocalDate? = null,
    val reachedAt: Instant? = null,
    /** Top-level tasks of the milestone, cancelled ones left out. */
    val progress: Progress = Progress.NONE,
) {
    val isReached: Boolean get() = reachedAt != null

    fun status(today: LocalDate): MilestoneStatus =
        when {
            isReached -> MilestoneStatus.REACHED
            dueDate != null && dueDate < today -> MilestoneStatus.LATE
            progress.total > 0 && progress.done == progress.total -> MilestoneStatus.READY
            else -> MilestoneStatus.OPEN
        }

    fun validate(): AppError.Validation? =
        if (title.isBlank()) {
            AppError.Validation(
                "title",
                "Title is empty",
                AppError.Validation.Reason.MISSING_TEXT,
            )
        } else {
            null
        }
}

/** [READY]: every task is done but the milestone is not marked reached yet. */
enum class MilestoneStatus { OPEN, READY, LATE, REACHED }

/** The milestone still to reach that comes first: the nearest due date, then the order of the list. */
fun List<ProjectMilestone>.nextOpen(): ProjectMilestone? =
    filterNot { it.isReached }.minWithOrNull(compareBy(nullsLast()) { it.dueDate })

/** What a project link points to: an address, a routine, a checklist or a calendar event. */
enum class ProjectLinkKind {
    URL,
    ROUTINE,
    CALENDAR_EVENT,
    CHECKLIST,
    ;

    companion object {
        fun fromStorage(value: String): ProjectLinkKind = entries.firstOrNull { it.name == value } ?: URL
    }
}
