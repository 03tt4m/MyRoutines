package it.matteopinna.myroutines.feature.analytics.data

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import it.matteopinna.myroutines.core.coroutines.AppDispatchers
import it.matteopinna.myroutines.core.work.expectedMinutes
import it.matteopinna.myroutines.database.AnalyticsQueries
import it.matteopinna.myroutines.database.SharesInRange
import it.matteopinna.myroutines.feature.analytics.domain.ActivityOutcome
import it.matteopinna.myroutines.feature.analytics.domain.ActivityRecord
import it.matteopinna.myroutines.feature.analytics.domain.Group
import it.matteopinna.myroutines.feature.analytics.domain.InterruptionCause
import it.matteopinna.myroutines.feature.analytics.domain.InterruptionRecord
import it.matteopinna.myroutines.feature.analytics.domain.Share
import it.matteopinna.myroutines.feature.analytics.domain.TaskRecord
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Instant

/** Time and tasks of a period: ledger entries, interruptions and the tasks that concern it. */
internal class AnalyticsWorkStreams(
    private val queries: AnalyticsQueries,
    private val dispatchers: AppDispatchers,
) {
    fun activities(from: Long, to: Long, zone: TimeZone): Flow<List<ActivityRecord>> =
        combine(
            queries.activityInRange(from, to).asFlow().mapToList(dispatchers.io),
            queries.sharesInRange(from, to).asFlow().mapToList(dispatchers.io),
        ) { rows, shares ->
            val byEntry = shares.groupBy { it.activity_id }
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
                    shares = byEntry[row.id].orEmpty().map { it.toShare() },
                    startMs = row.started_at,
                    endMs = row.ended_at,
                )
            }
        }

    private fun SharesInRange.toShare() =
        Share(
            durationMs = duration_ms ?: 0,
            taskId = task_id,
            taskTitle = task_title,
            project = group(project_id, project_name, project_color),
            category = group(category_id, category_name, category_color),
        )

    fun interruptions(from: Long, to: Long, zone: TimeZone): Flow<List<InterruptionRecord>> =
        queries.interruptionsInRange(from, to).asFlow().mapToList(dispatchers.io).map { rows ->
            rows.map { row ->
                InterruptionRecord(
                    category = InterruptionCause.fromStorage(row.category),
                    start = Instant.fromEpochMilliseconds(row.started_at).toLocalDateTime(zone),
                    durationMs = row.ended_at?.let { (it - row.started_at).coerceAtLeast(0) },
                )
            }
        }

    fun tasks(
        from: Long,
        to: Long,
        fromDay: String,
        toDay: String,
        zone: TimeZone,
    ): Flow<List<TaskRecord>> =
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

    private fun group(id: String?, name: String?, color: Long?): Group? =
        if (id != null && name != null) Group(id, name, (color ?: 0L).toInt()) else null

    private companion object {
        /** Ledger source of timer sessions: Focus, Pomodoro, stopwatch. */
        const val TIMER_SOURCE = "TIMER"
        const val COMPLETED = "COMPLETED"
    }
}
