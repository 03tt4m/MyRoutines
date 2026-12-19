package it.matteopinna.myroutines.feature.calendar.data

import it.matteopinna.myroutines.core.id.UuidV7Generator
import it.matteopinna.myroutines.core.time.minuteOfDay
import it.matteopinna.myroutines.feature.calendar.domain.CalendarEvent
import kotlinx.datetime.LocalDate

/**
 * Ids of the Planner blocks, derived from the day, the task (or goal) and the time of the block: two devices
 * that write the same plan before syncing write the same rows instead of two copies of each block (E-A9-1).
 */
internal object PlannerBlockIds {
    fun of(day: LocalDate, block: CalendarEvent): String {
        val owner = block.taskId ?: block.goalId?.let { "goal:$it" } ?: block.title.trim()
        val start = block.startTime?.minuteOfDay() ?: 0
        val end = block.endTime?.minuteOfDay() ?: 0
        val millis = day.toEpochDays().toLong() * DAY_MS + start * MINUTE_MS
        return UuidV7Generator.derived(millis, "planner:$day:$owner:$start:$end")
    }

    private const val MINUTE_MS = 60_000L
    private const val DAY_MS = 24 * 60 * MINUTE_MS
}
