package it.matteopinna.myroutines.feature.analytics.data

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import app.cash.sqldelight.coroutines.mapToOne
import it.matteopinna.myroutines.core.coroutines.AppDispatchers
import it.matteopinna.myroutines.core.work.expectedMinutes
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import it.matteopinna.myroutines.feature.analytics.domain.ActivityOutcome
import it.matteopinna.myroutines.feature.analytics.domain.ActivityRecord
import it.matteopinna.myroutines.feature.analytics.domain.AnalyticsData
import it.matteopinna.myroutines.feature.analytics.domain.AnalyticsSource
import it.matteopinna.myroutines.feature.analytics.domain.DayReviewRecord
import it.matteopinna.myroutines.feature.analytics.domain.GoalEventRecord
import it.matteopinna.myroutines.feature.analytics.domain.GoalEventType
import it.matteopinna.myroutines.feature.analytics.domain.Group
import it.matteopinna.myroutines.feature.analytics.domain.InterruptionCause
import it.matteopinna.myroutines.feature.analytics.domain.InterruptionRecord
import it.matteopinna.myroutines.feature.analytics.domain.MilestoneRecord
import it.matteopinna.myroutines.feature.analytics.domain.Period
import it.matteopinna.myroutines.feature.analytics.domain.PlannedBlock
import it.matteopinna.myroutines.feature.analytics.domain.RoutineRunRecord
import it.matteopinna.myroutines.feature.analytics.domain.RunState
import it.matteopinna.myroutines.feature.analytics.domain.TaskRecord
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Instant

/** Reads the ledger, tasks, Planner blocks, routines and reviews from the shared schema (ADR 0002). */
internal class SqlAnalyticsSource(
    private val database: MyRoutinesDatabase,
    private val dispatchers: AppDispatchers,
) : AnalyticsSource {
    private val queries = database.analyticsQueries

    override fun observe(period: Period, zone: TimeZone): Flow<AnalyticsData> {
        val from = period.start.atStartOfDayIn(zone).toEpochMilliseconds()
        val to =
            period.end
                .plus(1, DateTimeUnit.DAY)
                .atStartOfDayIn(zone)
                .toEpochMilliseconds()
        val fromDay = period.start.toString()
        val toDay = period.end.toString()

        val activities =
            queries.activityInRange(from, to).asFlow().mapToList(dispatchers.io).map { rows ->
                rows.map { row ->
                    ActivityRecord(
                        id = row.id,
                        title = row.title,
                        start = Instant.fromEpochMilliseconds(row.started_at).toLocalDateTime(zone),
                        durationMs = row.duration_ms,
                        focus = row.source == TIMER_SOURCE,
                        interruptions = row.interruptions.toInt(),
                        outcome = ActivityOutcome.fromStorage(row.outcome),
                        taskId = row.task_id,
                        taskTitle = row.task_title,
                        project = group(row.project_id, row.project_name, row.project_color),
                        category = group(row.category_id, row.category_name, row.category_color),
                        routineId = row.routine_id,
                    )
                }
            }
        val interruptions =
            queries.interruptionsInRange(from, to).asFlow().mapToList(dispatchers.io).map { rows ->
                rows.map { row ->
                    InterruptionRecord(
                        category = InterruptionCause.fromStorage(row.category),
                        start = Instant.fromEpochMilliseconds(row.started_at).toLocalDateTime(zone),
                        durationMs = row.ended_at?.let { (it - row.started_at).coerceAtLeast(0) },
                    )
                }
            }
        val tasks =
            queries.tasksInRange(from, to, fromDay, toDay).asFlow().mapToList(dispatchers.io).map { rows ->
                rows.map { row ->
                    TaskRecord(
                        id = row.id,
                        title = row.title,
                        done = row.state == COMPLETED,
                        completedOn =
                            row.completed_at?.let {
                                Instant
                                    .fromEpochMilliseconds(
                                        it,
                                    ).toLocalDateTime(zone)
                                    .date
                            },
                        plannedDate = row.planned_date?.let(LocalDate::parse),
                        dueDate = row.due_date?.let(LocalDate::parse),
                        estimateMinutes =
                            expectedMinutes(
                                row.estimate_minutes?.toInt(),
                                row.estimate_min_minutes?.toInt(),
                                row.estimate_max_minutes?.toInt(),
                            ),
                        trackedMs = row.tracked_ms ?: 0L,
                    )
                }
            }
        val blocks =
            queries.plannerBlocksInRange(fromDay, toDay).asFlow().mapToList(dispatchers.io).map { rows ->
                rows.map { row ->
                    PlannedBlock(
                        day = LocalDate.parse(row.start_date),
                        minutes = ((row.end_minute ?: 0L) - (row.start_minute ?: 0L)).toInt().coerceAtLeast(0),
                        taskId = row.task_id,
                    )
                }
            }
        val runs =
            queries.routineRunsInRange(fromDay, toDay).asFlow().mapToList(dispatchers.io).map { rows ->
                rows.map {
                    RoutineRunRecord(
                        it.routine_id,
                        it.title,
                        LocalDate.parse(it.day),
                        RunState.fromStorage(it.state),
                    )
                }
            }
        val reviews =
            queries.dayReviewsInRange(fromDay, toDay).asFlow().mapToList(dispatchers.io).map { rows ->
                rows.map { DayReviewRecord(LocalDate.parse(it.period_start), it.state == DONE, it.rating?.toInt()) }
            }
        val goalEvents =
            queries.goalEventsInRange(from, to).asFlow().mapToList(dispatchers.io).map { rows ->
                rows.map {
                    GoalEventRecord(
                        it.goal_id,
                        it.title,
                        GoalEventType.fromStorage(it.kind),
                        Instant.fromEpochMilliseconds(it.happened_at).toLocalDateTime(zone).date,
                    )
                }
            }
        val milestones =
            queries.milestonesReachedInRange(from, to).asFlow().mapToList(dispatchers.io).map { rows ->
                rows.mapNotNull {
                    it.reached_at?.let { reachedAt ->
                        MilestoneRecord(
                            it.title,
                            it.goal_title,
                            Instant.fromEpochMilliseconds(reachedAt).toLocalDateTime(zone).date,
                        )
                    }
                }
            }
        val activeGoals =
            queries
                .activeGoalCount()
                .asFlow()
                .mapToOne(dispatchers.io)
                .map { it.toInt() }
        return combine(
            activities,
            interruptions,
            tasks,
            blocks,
            runs,
            reviews,
            goalEvents,
            milestones,
            activeGoals,
        ) { values ->
            @Suppress("UNCHECKED_CAST")
            AnalyticsData(
                activities = values[0] as List<ActivityRecord>,
                interruptions = values[1] as List<InterruptionRecord>,
                tasks = values[2] as List<TaskRecord>,
                blocks = values[3] as List<PlannedBlock>,
                runs = values[4] as List<RoutineRunRecord>,
                reviews = values[5] as List<DayReviewRecord>,
                goalEvents = values[6] as List<GoalEventRecord>,
                milestones = values[7] as List<MilestoneRecord>,
                activeGoals = values[8] as Int,
            )
        }
    }

    private fun group(id: String?, name: String?, color: Long?): Group? =
        if (id != null && name != null) Group(id, name, (color ?: 0L).toInt()) else null

    private companion object {
        /** Ledger source of timer sessions: Focus, Pomodoro, stopwatch. */
        const val TIMER_SOURCE = "TIMER"
        const val COMPLETED = "COMPLETED"
        const val DONE = "DONE"
    }
}
