package it.matteopinna.myroutines.feature.analytics.data

import it.matteopinna.myroutines.core.coroutines.AppDispatchers
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import it.matteopinna.myroutines.feature.analytics.domain.ActivityRecord
import it.matteopinna.myroutines.feature.analytics.domain.AnalyticsData
import it.matteopinna.myroutines.feature.analytics.domain.AnalyticsSource
import it.matteopinna.myroutines.feature.analytics.domain.DayReviewRecord
import it.matteopinna.myroutines.feature.analytics.domain.GoalEventRecord
import it.matteopinna.myroutines.feature.analytics.domain.InterruptionRecord
import it.matteopinna.myroutines.feature.analytics.domain.MilestoneRecord
import it.matteopinna.myroutines.feature.analytics.domain.Period
import it.matteopinna.myroutines.feature.analytics.domain.PlannedBlock
import it.matteopinna.myroutines.feature.analytics.domain.RoutineRunRecord
import it.matteopinna.myroutines.feature.analytics.domain.TaskRecord
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.plus

/** Reads the ledger, tasks, Planner blocks, routines and reviews from the shared schema (ADR 0002). */
internal class SqlAnalyticsSource(
    private val database: MyRoutinesDatabase,
    private val dispatchers: AppDispatchers,
) : AnalyticsSource {
    private val work = AnalyticsWorkStreams(database.analyticsQueries, dispatchers)
    private val outcomes = AnalyticsOutcomeStreams(database.analyticsQueries, dispatchers)

    override fun observe(period: Period, zone: TimeZone): Flow<AnalyticsData> {
        val from = period.start.atStartOfDayIn(zone).toEpochMilliseconds()
        val to =
            period.end
                .plus(1, DateTimeUnit.DAY)
                .atStartOfDayIn(zone)
                .toEpochMilliseconds()
        val fromDay = period.start.toString()
        val toDay = period.end.toString()

        return combine(
            work.activities(from, to, zone),
            work.interruptions(from, to, zone),
            work.tasks(from, to, fromDay, toDay, zone),
            outcomes.blocks(fromDay, toDay),
            outcomes.runs(fromDay, toDay),
            outcomes.reviews(fromDay, toDay),
            outcomes.goalEvents(from, to, zone),
            outcomes.milestones(from, to, zone),
            outcomes.activeGoals(),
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
}
