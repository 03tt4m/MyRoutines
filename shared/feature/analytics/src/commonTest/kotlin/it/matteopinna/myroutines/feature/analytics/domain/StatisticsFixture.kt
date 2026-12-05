package it.matteopinna.myroutines.feature.analytics.domain

import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime

abstract class StatisticsFixture {
    internal val week = Period.of(PeriodKind.WEEK, LocalDate(2026, 11, 26)) // 23 - 29 Nov

    internal val today = LocalDate(2026, 11, 26)

    internal val minute = 60_000L

    internal fun activity(
        day: Int,
        hour: Int,
        minutes: Int,
        focus: Boolean = true,
        interruptions: Int = 0,
        taskId: String? = null,
        category: Group? = null,
        project: Group? = null,
        outcome: ActivityOutcome = ActivityOutcome.COMPLETED,
    ) = ActivityRecord(
        id = "a-$day-$hour",
        title = "Studio",
        start = LocalDateTime(2026, 11, day, hour, 0),
        durationMs = minutes * minute,
        focus = focus,
        interruptions = interruptions,
        outcome = outcome,
        taskId = taskId,
        taskTitle = taskId?.let { "Task $it" },
        project = project,
        category = category,
    )

    internal fun task(
        id: String,
        done: Boolean,
        completedOn: LocalDate? = null,
        plannedDate: LocalDate? = null,
        dueDate: LocalDate? = null,
        estimate: Int? = null,
        trackedMin: Int = 0,
    ) = TaskRecord(id, "Task $id", done, completedOn, plannedDate, dueDate, estimate, trackedMin * minute)
}
