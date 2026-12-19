package it.matteopinna.myroutines.sync.calendar

import it.matteopinna.myroutines.core.time.ZoneProvider
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import it.matteopinna.myroutines.database.SelectTaskCopyCandidates
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.plus

internal const val TASK_COPY_PREFIX = "task:"

/** Google cannot strike a title through: a completed task shows this before its title, and loses it if reopened. */
internal const val DONE_PREFIX = "✓ "

private const val MINUTES_PER_DAY = 24L * 60
private const val TASKS_UP_TO_MINUTES = 15L
private const val QUICK_MINUTES = 5L
private val droppedStates = setOf("CANCELLED", "ARCHIVED")

/**
 * Null when the task has no planned day or should not be copied to Calendar. A whole-day copy of a task left
 * open, whose deadline is that same day, is not kept as history: Google Tasks already shows the deadline, and
 * both on the same day would be one thing twice (ADR 0057). Copies with a time stay.
 */
internal fun SelectTaskCopyCandidates.source(
    zones: ZoneProvider,
    today: LocalDate,
    events: TaskEvents = TaskEvents(""),
): CopySource? {
    val day = planned_date?.let(LocalDate::parse)
    val minute = planned_minute
    if (deleted_at != null || state in droppedStates) return null
    if (day == null) return null
    if (isDuplicateOfDeadline(day, today)) return null
    val minutes = duration_minutes?.takeIf { it > 0 } ?: if (size == "QUICK") QUICK_MINUTES else TASKS_UP_TO_MINUTES
    val end = minute?.plus(minutes)
    return CopySource(
        id = id,
        title = events.titleOf(title, done = state == "COMPLETED"),
        notes = notes,
        location = place_title.orEmpty(),
        kind = "EVENT",
        startDate = day.toString(),
        startMinute = minute,
        endDate = end?.let { day.plus((it / MINUTES_PER_DAY).toInt(), DateTimeUnit.DAY).toString() } ?: day.toString(),
        endMinute = end?.rem(MINUTES_PER_DAY),
        timeZone = zones.current().id,
        recurrence = "NONE",
        interval = 1,
        days = 0,
        until = null,
        excludedDates = "",
        projectIds = setOfNotNull(project_id),
        categoryIds = setOfNotNull(category_id, project_category_id),
    )
}

/** Completed later, on Tasks, it does not bring back the copy already taken off (E-A3-3). */
private fun SelectTaskCopyCandidates.isDuplicateOfDeadline(day: LocalDate, today: LocalDate): Boolean =
    planned_minute == null && day < today && due_date == planned_date &&
        (state != "COMPLETED" || copy_calendar_id == null)

/** True for the link of a commitment turned into a task: not a copy of the app's, its event stays. */
internal fun MyRoutinesDatabase.isConvertedCommitment(key: String): Boolean =
    key.startsWith(TASK_COPY_PREFIX) &&
        taskQueries.selectById(key.removePrefix(TASK_COPY_PREFIX)).executeAsOneOrNull()?.origin_event != null
