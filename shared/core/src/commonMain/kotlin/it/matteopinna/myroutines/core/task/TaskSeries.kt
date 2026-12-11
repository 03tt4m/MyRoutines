package it.matteopinna.myroutines.core.task

import it.matteopinna.myroutines.core.error.Outcome
import kotlinx.datetime.LocalDate

/** Which occurrences of a repeating task a change goes to. */
enum class SeriesReach {
    THIS,
    FOLLOWING,
    ALL,
}

/** The series behind a repeating task, for whoever changes one of its occurrences. */
interface TaskSeries {
    /** What the occurrence passes on to the others, taken before editing it; null without a series. */
    suspend fun snapshot(taskId: String): String?

    /**
     * After editing the occurrence: carries the change to the open ones [reach] covers, or keeps it out of the
     * next ones. Days are never carried.
     */
    suspend fun applyEdit(taskId: String, before: String, reach: SeriesReach): Outcome<Unit>

    /** The task of the repetition on [day], created now if it was only foreseen. */
    suspend fun createOccurrence(recurrenceId: String, day: LocalDate): Outcome<String>

    /** Whether the series of [taskId] repeats on the planned day, so that moving it can move the others. */
    suspend fun carriesPlannedDay(taskId: String): Boolean

    /**
     * After the day of the occurrence changed from [plannedFrom] or [dueFrom]: moves the ones [reach] covers and
     * the days still to come.
     */
    suspend fun moveDays(
        taskId: String,
        plannedFrom: LocalDate?,
        dueFrom: LocalDate?,
        reach: SeriesReach,
    ): Outcome<Unit>

    /** Everything a change to the series of [taskId] can touch, to take it back; null without a series. */
    suspend fun capture(taskId: String): String?

    /** Puts the open occurrences back as [captured]. */
    suspend fun restore(captured: String): Outcome<Unit>
}
