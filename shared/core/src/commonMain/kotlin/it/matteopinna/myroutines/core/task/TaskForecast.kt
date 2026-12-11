package it.matteopinna.myroutines.core.task

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.datetime.LocalDate

/** A repetition of a repeating task that is still to be created: shown in time, not yet a task. */
data class ForecastTask(
    /** The latest occurrence of the series, which is what opens. */
    val taskId: String,
    val recurrenceId: String,
    val day: LocalDate,
    val title: String,
    /** True when the series keeps its day as planned day, false when it is the deadline. */
    val planned: Boolean,
    val minute: Int?,
    val durationMinutes: Int?,
    val quick: Boolean,
    val hardDeadline: Boolean,
    val color: Int,
)

/** The coming repetitions of repeating tasks, worked out from their rules without writing anything. */
fun interface TaskForecast {
    fun observe(from: LocalDate, to: LocalDate): Flow<List<ForecastTask>>

    companion object {
        val NONE = TaskForecast { _, _ -> flowOf(emptyList()) }
    }
}
