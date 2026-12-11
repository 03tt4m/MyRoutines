package it.matteopinna.myroutines.sync.tasks

import it.matteopinna.myroutines.core.time.ZoneProvider
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import it.matteopinna.myroutines.database.Task
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock

/**
 * Where a task lives on Google: a task with a planned day is an event and leaves Google Tasks; one that was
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

    /** Google Tasks receives an explicit deadline, never a day used only for planning. */
    fun snapshot(task: Task): TaskSnapshot = task.snapshot()
}
