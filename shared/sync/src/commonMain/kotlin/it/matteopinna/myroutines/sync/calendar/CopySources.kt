package it.matteopinna.myroutines.sync.calendar

import it.matteopinna.myroutines.core.routine.RepeatUnit
import it.matteopinna.myroutines.core.routine.RoutineSchedule
import it.matteopinna.myroutines.core.time.ZoneProvider
import it.matteopinna.myroutines.database.SelectCopyCandidates
import it.matteopinna.myroutines.database.SelectRoutineCopyCandidates
import kotlinx.coroutines.flow.first
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Instant

private const val MINUTES_PER_DAY = 24L * 60
private val ROUTINE_ANCHOR = LocalDate(2000, 1, 3) // Monday: stable DTSTART so the copy does not shift daily.

/** An internal event as the copy rules and the Google body see it. */
internal fun SelectCopyCandidates.source() =
    CopySource(
        id = id,
        title = title,
        notes = notes,
        location = location,
        kind = kind,
        startDate = start_date,
        startMinute = start_minute,
        endDate = end_date,
        endMinute = end_minute,
        timeZone = time_zone,
        recurrence = recurrence,
        interval = repeat_interval,
        days = repeat_days,
        until = repeat_until,
        excludedDates = excluded_dates,
        projectIds = listOfNotNull(calendar_project_id.takeIf(String::isNotBlank), task_project_id).toSet(),
        categoryIds =
            listOfNotNull(calendar_project_category_id, task_category_id, task_project_category_id).toSet(),
    )

/** The weekly or daily Google event of a scheduled routine with a preferred time and estimated steps. */
internal fun SelectRoutineCopyCandidates.routineCopy(
    target: String,
    zones: ZoneProvider,
): EventCopy? {
    val preferred = preferred_minute ?: return null
    val stored =
        RoutineSchedule.fromStorage(
            days,
            repeat_unit,
            repeat_interval,
            anchor_day,
            excluded_dates,
            schedule_history,
        )
    // A routine that stopped repeating keeps its past days on Google too: the old rule, ended before the change.
    val ended = stored.past.lastOrNull()?.takeIf { !stored.isScheduled }
    val schedule =
        ended?.let { RoutineSchedule(it.days, it.unit, it.interval, it.anchor, stored.excluded) } ?: stored
    val until = ended?.until?.minus(1, DateTimeUnit.DAY)
    val timed = chosen_step_count > 0L && missing_estimates <= 0L && duration_minutes > 0L
    if (!schedule.isScheduled || !timed) {
        return null
    }
    val zone = zones.current()
    // Step 4b: a repetition every N weeks or days counts from its anchor, as in the app.
    val anchor = schedule.anchor ?: Instant.fromEpochMilliseconds(created_at).toLocalDateTime(zone).date
    val start =
        when {
            schedule.unit == RepeatUnit.DAY -> {
                anchor
            }

            else -> {
                val firstWeekday = DayOfWeek.entries.first { it in schedule.days }
                val monday =
                    if (schedule.interval ==
                        1
                    ) {
                        ROUTINE_ANCHOR
                    } else {
                        anchor.minus(anchor.dayOfWeek.ordinal, DateTimeUnit.DAY)
                    }
                monday.plus(firstWeekday.ordinal, DateTimeUnit.DAY)
            }
        }
    val endMinuteTotal = preferred + duration_minutes
    val end = start.plus((endMinuteTotal / MINUTES_PER_DAY).toInt(), DateTimeUnit.DAY)
    val source =
        CopySource(
            id = id,
            title = title,
            notes = notes,
            location = "",
            kind = "EVENT",
            startDate = start.toString(),
            startMinute = preferred,
            endDate = end.toString(),
            endMinute = endMinuteTotal % MINUTES_PER_DAY,
            timeZone = zone.id,
            recurrence = if (schedule.unit == RepeatUnit.DAY) "DAILY" else "WEEKLY",
            interval = schedule.interval.toLong(),
            days = if (schedule.unit == RepeatUnit.DAY) 0L else schedule.storedDays().toLong(),
            until = until?.toString(),
            excludedDates = schedule.storedExcluded(),
        )
    return EventCopies.copyOf(source, target, includeBlocks = false)
}
