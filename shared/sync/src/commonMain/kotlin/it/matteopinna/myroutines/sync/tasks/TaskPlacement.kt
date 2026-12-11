package it.matteopinna.myroutines.sync.tasks

import it.matteopinna.myroutines.core.time.ZoneProvider
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import it.matteopinna.myroutines.database.Task
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock

/**
 * Where a task lives on Google: a task with a day and time is an event and leaves Google Tasks; one that was
 * not done on its day goes back to Tasks (its event stays on Calendar as history) until it is scheduled again.
 */
internal class TaskPlacement(
    private val database: MyRoutinesDatabase,
    private val clock: Clock,
    private val zones: ZoneProvider,
) {
    fun isOnCalendar(task: Task): Boolean {
        if (!task.hasCalendarCopy(database)) return false
        val day = task.planned_date ?: return false
        val today =
            clock
                .now()
                .toLocalDateTime(zones.current())
                .date
                .toString()
        return task.isClosed() || day >= today
    }

    /**
     * The fields for Google Tasks. An open task past its deadline and not planned for a later day shows on that
     * deadline, so Google marks it overdue from the day it was due.
     */
    fun snapshot(task: Task): TaskSnapshot {
        val fields = task.snapshot()
        val due = task.due_date ?: return fields
        val today = today()
        val plannedAhead = task.planned_date?.let { it >= today } == true
        return if (task.isClosed() || due >= today || plannedAhead) fields else fields.copy(due = due)
    }

    private fun today(): String =
        clock
            .now()
            .toLocalDateTime(zones.current())
            .date
            .toString()
}
