package it.matteopinna.myroutines.sync.calendar

import it.matteopinna.myroutines.core.time.ZoneProvider
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import it.matteopinna.myroutines.database.SelectTaskCopyCandidates
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.plus

internal const val TASK_COPY_PREFIX = "task:"

private const val MINUTES_PER_DAY = 24L * 60
private const val TASKS_UP_TO_MINUTES = 15L
private val droppedStates = setOf("CANCELLED", "ARCHIVED")

/** Null when the task no longer belongs on Calendar (ADR 0046): its copy, if any, is removed. */
internal fun SelectTaskCopyCandidates.source(zones: ZoneProvider): CopySource? {
    val day = planned_date?.let(LocalDate::parse)
    val minute = planned_minute
    if (deleted_at != null || state in droppedStates) return null
    if (day == null || minute == null) return null
    // Quick and normal tasks (up to a quarter of an hour) are Google Tasks; only longer ones go on Calendar.
    val minutes = duration_minutes?.takeIf { it > TASKS_UP_TO_MINUTES } ?: return null
    val end = minute + minutes
    return CopySource(
        id = id,
        title = title,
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
