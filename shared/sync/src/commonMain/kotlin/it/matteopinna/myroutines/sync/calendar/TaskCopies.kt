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
 * Quick and normal tasks (up to a quarter of an hour) are Google Tasks, which have no time: on Calendar they
 * only go to the calendar of the task events (ADR 0048). Longer ones are copied like events (ADR 0046).
 */
internal fun SelectTaskCopyCandidates.isShort(): Boolean = (duration_minutes ?: 0) <= TASKS_UP_TO_MINUTES

/** Null when the task has no place on Calendar: its copy, if any, is removed. */
internal fun SelectTaskCopyCandidates.source(zones: ZoneProvider): CopySource? {
    val day = planned_date?.let(LocalDate::parse)
    val minute = planned_minute
    if (deleted_at != null || state in droppedStates) return null
    if (day == null || minute == null) return null
    val minutes = duration_minutes?.takeIf { it > 0 } ?: if (size == "QUICK") QUICK_MINUTES else TASKS_UP_TO_MINUTES
    val end = minute + minutes
    return CopySource(
        id = id,
        title = if (state == "COMPLETED") DONE_PREFIX + title else title,
        notes = notes,
        location = place_title.orEmpty(),
        kind = "EVENT",
        startDate = day.toString(),
        startMinute = minute,
        endDate = day.plus((end / MINUTES_PER_DAY).toInt(), DateTimeUnit.DAY).toString(),
        endMinute = end % MINUTES_PER_DAY,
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

/** True for the link of a commitment turned into a task: not a copy of the app's, its event stays. */
internal fun MyRoutinesDatabase.isConvertedCommitment(key: String): Boolean =
    key.startsWith(TASK_COPY_PREFIX) &&
        taskQueries.selectById(key.removePrefix(TASK_COPY_PREFIX)).executeAsOneOrNull()?.origin_event != null
