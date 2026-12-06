package it.matteopinna.myroutines.feature.goals.data

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import it.matteopinna.myroutines.core.coroutines.AppDispatchers
import it.matteopinna.myroutines.core.time.localDate
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import it.matteopinna.myroutines.feature.goals.domain.Goal
import it.matteopinna.myroutines.feature.goals.domain.GoalData
import it.matteopinna.myroutines.feature.goals.domain.GoalEvent
import it.matteopinna.myroutines.feature.goals.domain.GoalEventKind
import it.matteopinna.myroutines.feature.goals.domain.GoalFacts
import it.matteopinna.myroutines.feature.goals.domain.GoalKind
import it.matteopinna.myroutines.feature.goals.domain.GoalLink
import it.matteopinna.myroutines.feature.goals.domain.Levels
import it.matteopinna.myroutines.feature.goals.domain.LinkOption
import it.matteopinna.myroutines.feature.goals.domain.LinkType
import it.matteopinna.myroutines.feature.goals.domain.LinkedTask
import it.matteopinna.myroutines.feature.goals.domain.LoggedTime
import it.matteopinna.myroutines.feature.goals.domain.ManualEntry
import it.matteopinna.myroutines.feature.goals.domain.Milestone
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlin.time.Instant
import it.matteopinna.myroutines.database.Goal as GoalRow

private const val MS_PER_MINUTE = 60_000.0

/** Goals as the screens read them: with their activity, tasks, entries, milestones, links and history. */
@OptIn(ExperimentalCoroutinesApi::class)
internal class GoalStreams(
    database: MyRoutinesDatabase,
    private val dispatchers: AppDispatchers,
) {
    private val goals = database.goalQueries
    private val links = database.goalLinkQueries
    private val milestones = database.goalMilestoneQueries
    private val entries = database.goalEntryQueries
    private val events = database.goalEventQueries

    fun observeAll(zone: TimeZone): Flow<List<GoalData>> {
        val base =
            combine(
                goals.selectAll().asFlow().mapToList(dispatchers.io),
                milestones.selectAll(::toMilestone).asFlow().mapToList(dispatchers.io),
                entries.selectAll(::toEntry).asFlow().mapToList(dispatchers.io),
                links.countAll { goalId, count -> goalId to count.toInt() }.asFlow().mapToList(dispatchers.io),
            ) { goalRows, milestoneList, entryList, counts -> Base(goalRows, milestoneList, entryList, counts.toMap()) }
        return base.flatMapLatest { data ->
            val from =
                data.goals
                    .minOfOrNull { it.start_date }
                    ?.let { LocalDate.parse(it).atStartOfDayIn(zone).toEpochMilliseconds() } ?: Long.MAX_VALUE
            combine(
                linkedActivity(from, zone),
                linkedTasks(zone),
            ) { activity, tasks -> assemble(data, activity, tasks) }
        }
    }

    private fun linkedActivity(from: Long, zone: TimeZone): Flow<List<Pair<String, LoggedTime>>> =
        goals
            .selectLinkedActivity(from) { goalId, _, startedAt, durationMs ->
                goalId to
                    LoggedTime(
                        Instant.fromEpochMilliseconds(startedAt).localDate(zone),
                        durationMs / MS_PER_MINUTE,
                    )
            }.asFlow()
            .mapToList(dispatchers.io)

    private fun linkedTasks(zone: TimeZone): Flow<List<Pair<String, LinkedTask>>> =
        goals
            .selectLinkedTasks { goalId, id, completedAt ->
                goalId to LinkedTask(id, completedAt?.let { Instant.fromEpochMilliseconds(it).localDate(zone) })
            }.asFlow()
            .mapToList(dispatchers.io)

    private fun assemble(
        data: Base,
        activity: List<Pair<String, LoggedTime>>,
        tasks: List<Pair<String, LinkedTask>>,
    ): List<GoalData> {
        val activityByGoal = activity.groupBy({ it.first }, { it.second })
        val tasksByGoal = tasks.groupBy({ it.first }, { it.second })
        val milestonesByGoal = data.milestones.groupBy { it.goalId }
        val entriesByGoal = data.entries.groupBy { it.goalId }
        val own =
            data.goals.map { row ->
                GoalData(
                    goal = row.toDomain(),
                    facts = GoalFacts(activityByGoal[row.id].orEmpty(), tasksByGoal[row.id].orEmpty()),
                    entries = entriesByGoal[row.id].orEmpty(),
                    milestones = milestonesByGoal[row.id].orEmpty(),
                    linkCount = data.linkCounts[row.id] ?: 0,
                )
            }
        // Compound goals can hold compound goals: attach the subgoals from the top, with a depth limit.
        val byParent = own.filter { it.goal.parentId != null }.groupBy { it.goal.parentId }

        fun withSubgoals(item: GoalData, depth: Int): GoalData =
            if (item.goal.kind != GoalKind.COMPOUND || depth > Goal.MAX_DEPTH) {
                item
            } else {
                item.copy(subgoals = byParent[item.goal.id].orEmpty().map { withSubgoals(it, depth + 1) })
            }
        return own.map { withSubgoals(it, 1) }
    }

    fun observeLinks(goalId: String): Flow<List<GoalLink>> =
        links
            .selectForGoal(
                goalId,
            ) { id, type, targetId, title ->
                val kind = LinkType.fromStorage(type)
                GoalLink(id, kind, targetId, title ?: targetId.takeIf { kind == LinkType.KEYWORD })
            }.asFlow()
            .mapToList(dispatchers.io)

    fun observeHistory(goalId: String): Flow<List<GoalEvent>> =
        events
            .selectForGoal(goalId)
            .asFlow()
            .mapToList(dispatchers.io)
            .map { rows ->
                rows.map { row ->
                    GoalEvent(
                        id = row.id,
                        kind = GoalEventKind.fromStorage(row.kind),
                        at = Instant.fromEpochMilliseconds(row.happened_at),
                        oldLevels = row.old_target?.let { Levels(row.old_minimum, it, row.old_ideal) },
                        newLevels = row.new_target?.let { Levels(row.new_minimum, it, row.new_ideal) },
                        oldDueDate = row.old_due_date?.let(LocalDate::parse),
                        newDueDate = row.new_due_date?.let(LocalDate::parse),
                        reason = row.reason,
                    )
                }
            }

    fun observeLinkOptions(): Flow<List<LinkOption>> =
        goals
            .selectLinkOptions { type, id, title -> LinkOption(LinkType.fromStorage(type), id, title) }
            .asFlow()
            .mapToList(dispatchers.io)

    private class Base(
        val goals: List<GoalRow>,
        val milestones: List<Milestone>,
        val entries: List<ManualEntry>,
        val linkCounts: Map<String, Int>,
    )
}
