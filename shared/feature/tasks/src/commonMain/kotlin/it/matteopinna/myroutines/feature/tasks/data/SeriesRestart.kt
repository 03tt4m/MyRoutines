package it.matteopinna.myroutines.feature.tasks.data

import it.matteopinna.myroutines.feature.tasks.domain.RecurrenceRule
import it.matteopinna.myroutines.feature.tasks.domain.TaskState
import it.matteopinna.myroutines.database.Task as TaskRow

/** A series set up a moment ago is still being written: giving its task a day starts it again from there. */
private const val NEW_SERIES_MS = 2 * 60 * 60 * 1000L

internal class SeriesRestart(
    private val store: SeriesStore,
) {
    /** True for the first occurrence of a series made minutes ago, with nothing done or closed in it yet. */
    fun isNew(task: TaskRow): Boolean {
        val series = store.activeSeries(task) ?: return false
        if (task.occurrence_date != series.start_date) return false
        if (store.now() - series.created_at > NEW_SERIES_MS) return false
        val all = store.tasks.selectOccurrences(series.id).executeAsList()
        return all.all { TaskState.fromStorage(it.state).isOpen }
    }

    /**
     * Takes [task] out of its new series, with the occurrences made ahead, and gives back the rule so the series
     * can start again from the day the task has now.
     */
    fun detach(task: TaskRow): RecurrenceRule? {
        if (!isNew(task)) return null
        val series = store.activeSeries(task) ?: return null
        val rule = series.toRule()
        store.delete(store.openOccurrences(series.id).filter { it.id != task.id }, store.now())
        store.series.setEnded(endedAt = store.now(), updatedAt = store.now(), id = series.id)
        store.recordSeries(series.id)
        store.tasks.setRecurrence(
            recurrenceId = null,
            occurrenceDate = null,
            // The deadline given only to start the series goes, now that the task has a day of its own.
            dueDate =
                task.due_date?.takeUnless {
                    it == series.start_date &&
                        task.planned_date.let { day -> day != null && day != it }
                },
            updatedAt = store.now(),
            id = task.id,
        )
        store.record(task.id)
        return rule
    }
}
