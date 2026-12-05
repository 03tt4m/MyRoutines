package it.matteopinna.myroutines.feature.analytics.data

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import app.cash.sqldelight.coroutines.mapToOne
import it.matteopinna.myroutines.core.coroutines.AppDispatchers
import it.matteopinna.myroutines.database.AnalyticsQueries
import it.matteopinna.myroutines.feature.analytics.domain.DayReviewRecord
import it.matteopinna.myroutines.feature.analytics.domain.GoalEventRecord
import it.matteopinna.myroutines.feature.analytics.domain.GoalEventType
import it.matteopinna.myroutines.feature.analytics.domain.MilestoneRecord
import it.matteopinna.myroutines.feature.analytics.domain.PlannedBlock
import it.matteopinna.myroutines.feature.analytics.domain.RoutineRunRecord
import it.matteopinna.myroutines.feature.analytics.domain.RunState
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Instant

/** Plans, routines, reviews and goals of a period. */
internal class AnalyticsOutcomeStreams(
    private val queries: AnalyticsQueries,
    private val dispatchers: AppDispatchers,
) {
    fun blocks(fromDay: String, toDay: String): Flow<List<PlannedBlock>> =
        queries.plannerBlocksInRange(fromDay, toDay).asFlow().mapToList(dispatchers.io).map { rows ->
            rows.map { row ->
                PlannedBlock(
                    day = LocalDate.parse(row.start_date),
                    minutes = ((row.end_minute ?: 0L) - (row.start_minute ?: 0L)).toInt().coerceAtLeast(0),
                    taskId = row.task_id,
                )
            }
        }

    fun runs(fromDay: String, toDay: String): Flow<List<RoutineRunRecord>> =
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

    fun reviews(fromDay: String, toDay: String): Flow<List<DayReviewRecord>> =
        queries.dayReviewsInRange(fromDay, toDay).asFlow().mapToList(dispatchers.io).map { rows ->
            rows.map { DayReviewRecord(LocalDate.parse(it.period_start), it.state == DONE, it.rating?.toInt()) }
        }

    fun goalEvents(from: Long, to: Long, zone: TimeZone): Flow<List<GoalEventRecord>> =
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

    fun milestones(from: Long, to: Long, zone: TimeZone): Flow<List<MilestoneRecord>> =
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

    fun activeGoals(): Flow<Int> =
        queries
            .activeGoalCount()
            .asFlow()
            .mapToOne(dispatchers.io)
            .map { it.toInt() }

    private companion object {
        const val DONE = "DONE"
    }
}
