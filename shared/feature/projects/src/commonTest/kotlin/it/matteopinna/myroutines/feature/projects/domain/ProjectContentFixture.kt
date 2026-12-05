package it.matteopinna.myroutines.feature.projects.domain

import it.matteopinna.myroutines.feature.tasks.domain.Priority
import it.matteopinna.myroutines.feature.tasks.domain.Progress
import it.matteopinna.myroutines.feature.tasks.domain.ProjectMilestone
import it.matteopinna.myroutines.feature.tasks.domain.Task
import it.matteopinna.myroutines.feature.tasks.domain.TaskState
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import kotlin.time.Instant

abstract class ProjectContentFixture {
    // Thursday.
    internal val today = LocalDate(2026, 11, 26)

    internal val zone = TimeZone.UTC

    internal fun task(
        id: String,
        state: TaskState = TaskState.TODO,
        due: LocalDate? = null,
        planned: LocalDate? = null,
        milestone: String? = null,
        completedAt: Instant? = null,
    ) = Task(
        id = id,
        parentId = null,
        title = id,
        notes = "",
        state = state,
        priority = Priority.NONE,
        asap = false,
        dueDate = due,
        hardDeadline = false,
        plannedDate = planned,
        estimateMinutes = null,
        createdAt = Instant.fromEpochMilliseconds(0),
        completedAt = completedAt,
        milestoneId = milestone,
    )

    internal fun milestone(
        id: String,
        due: LocalDate? = null,
        reached: Boolean = false,
        progress: Progress = Progress.NONE,
    ) =
        ProjectMilestone(
            id = id,
            projectId = "p",
            title = id,
            dueDate = due,
            reachedAt = if (reached) Instant.fromEpochMilliseconds(1) else null,
            progress = progress,
        )

    internal fun at(day: LocalDate, hour: Int = 10): Instant =
        LocalDateTime(day.year, day.month, day.day, hour, 0).toInstant(zone)
}
