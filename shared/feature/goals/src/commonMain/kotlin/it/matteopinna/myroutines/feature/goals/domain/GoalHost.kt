package it.matteopinna.myroutines.feature.goals.domain

import it.matteopinna.myroutines.core.error.Outcome
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime

/** What a goal asks of the rest of the app, which this module does not depend on. */
interface GoalHost {
    /**
     * Records time spent on [goal] from [start] to [end] (the next day when [end] is not after [start]):
     * progress on the goal, a completed task and a calendar event, all titled [title].
     */
    suspend fun logTime(
        goal: Goal,
        day: LocalDate,
        start: LocalTime,
        end: LocalTime,
        title: String,
    ): Outcome<Unit>

    /** The id of the tag called [name], created if it does not exist yet. */
    suspend fun createTag(name: String): Outcome<String>
}
