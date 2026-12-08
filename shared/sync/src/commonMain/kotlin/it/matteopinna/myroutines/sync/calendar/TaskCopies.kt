package it.matteopinna.myroutines.sync.calendar

import it.matteopinna.myroutines.core.time.ZoneProvider
import it.matteopinna.myroutines.database.SelectTaskCopyCandidates
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.plus

internal const val TASK_COPY_PREFIX = "task:"

private const val MINUTES_PER_DAY = 24L * 60
private val droppedStates = setOf("CANCELLED", "ARCHIVED")

/** Null when the task no longer belongs on Calendar (ADR 0046): its copy, if any, is removed. */
internal fun SelectTaskCopyCandidates.source(zones: ZoneProvider): CopySource? {
    val day = planned_date?.let(LocalDate::parse)
    val minute = planned_minute
    val minutes = duration_minutes
    val timed = size == "TIMED" && minutes != null && minutes > 0
    val dropped = deleted_at != null || state in droppedStates
    if (dropped || !timed) return null
    if (day == null || minute == null) return null
    val end = minute + requireNotNull(minutes)
    return CopySource(
        id = id,
        title = title,
        notes = notes,
        location = "",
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
