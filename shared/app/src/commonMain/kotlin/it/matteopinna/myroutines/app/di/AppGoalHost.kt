package it.matteopinna.myroutines.app.di

import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.core.time.ZoneProvider
import it.matteopinna.myroutines.feature.calendar.domain.CalendarEvent
import it.matteopinna.myroutines.feature.calendar.domain.EventRepository
import it.matteopinna.myroutines.feature.goals.domain.Goal
import it.matteopinna.myroutines.feature.goals.domain.GoalHost
import it.matteopinna.myroutines.feature.goals.domain.GoalRepository
import it.matteopinna.myroutines.feature.tasks.domain.LabelRepository
import it.matteopinna.myroutines.feature.tasks.domain.TaskDetails
import it.matteopinna.myroutines.feature.tasks.domain.TaskRepository
import it.matteopinna.myroutines.feature.tasks.domain.TaskState
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.plus

private const val MINUTES_PER_HOUR = 60
private const val MINUTES_PER_DAY = 1440

/** Joins goals to tasks, calendar and tags. */
internal class AppGoalHost(
    private val goals: GoalRepository,
    private val tasks: TaskRepository,
    private val events: EventRepository,
    private val labels: LabelRepository,
    private val zones: ZoneProvider,
) : GoalHost {
    override suspend fun logTime(
        goal: Goal,
        day: LocalDate,
        start: LocalTime,
        end: LocalTime,
        title: String,
    ): Outcome<Unit> {
        val overnight = end <= start
        val minutes =
            (end.hour - start.hour) * MINUTES_PER_HOUR + (end.minute - start.minute) +
                if (overnight) MINUTES_PER_DAY else 0
        val entry = goals.addEntry(goal.id, day, minutes.toDouble(), title)
        if (entry is Outcome.Failure) return entry
        return when (val task = tasks.create(TaskDetails(title = title, plannedDate = day))) {
            is Outcome.Failure -> {
                task
            }

            is Outcome.Success -> {
                val endDay = if (overnight) day.plus(1, DateTimeUnit.DAY) else day
                completeAndSchedule(
                    CalendarEvent(
                        id = "",
                        title = title,
                        startDate = day,
                        startTime = start,
                        endDate = endDay,
                        endTime = end,
                        timeZone = zones.current(),
                        taskId = task.value,
                    ),
                    task.value,
                )
            }
        }
    }

    private suspend fun completeAndSchedule(event: CalendarEvent, taskId: String): Outcome<Unit> {
        val completed = tasks.setState(taskId, TaskState.COMPLETED)
        if (completed is Outcome.Failure) return completed
        return when (val saved = events.save(event)) {
            is Outcome.Success -> Outcome.Success(Unit)
            is Outcome.Failure -> saved
        }
    }

    override suspend fun createTag(name: String): Outcome<String> = labels.tagNamed(name)
}
