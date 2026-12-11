package it.matteopinna.myroutines.feature.calendar.domain

import it.matteopinna.myroutines.core.error.Outcome
import kotlinx.datetime.LocalDate

/** The three kinds of task the user picks from (ADR 0046); the names are the stored ones. */
enum class TaskKindChoice {
    QUICK,
    NORMAL,
    TIMED,
}

/** What the quick card of the calendar may change in a task. */
data class TaskShape(
    val title: String,
    val day: LocalDate?,
    /** Minute of the day it starts at; null means any time of [day]. */
    val minute: Int?,
    val kind: TaskKindChoice,
    /** How long it takes, used when [kind] is [TaskKindChoice.TIMED]. */
    val minutes: Int,
    /** The name of its place; blank for none. */
    val place: String = "",
)

/** Tasks created or retimed from the calendar, without opening their page. */
interface QuickTasks {
    suspend fun load(id: String): TaskShape?

    /** Returns the id of the new task. */
    suspend fun create(shape: TaskShape): Outcome<String>

    /** Title, day, time, kind and place; only what changed is written. */
    suspend fun save(id: String, shape: TaskShape): Outcome<Unit>
}
