package it.matteopinna.myroutines.feature.goals.data

import it.matteopinna.myroutines.core.coroutines.AppDispatchers
import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.core.id.IdGenerator
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import it.matteopinna.myroutines.feature.goals.domain.Goal
import it.matteopinna.myroutines.feature.goals.domain.GoalData
import it.matteopinna.myroutines.feature.goals.domain.GoalEvent
import it.matteopinna.myroutines.feature.goals.domain.GoalLink
import it.matteopinna.myroutines.feature.goals.domain.GoalRepository
import it.matteopinna.myroutines.feature.goals.domain.GoalState
import it.matteopinna.myroutines.feature.goals.domain.Levels
import it.matteopinna.myroutines.feature.goals.domain.LinkOption
import it.matteopinna.myroutines.feature.goals.domain.LinkType
import kotlinx.coroutines.flow.Flow
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlin.time.Clock

internal class SqlGoalRepository(
    database: MyRoutinesDatabase,
    sync: GoalSync,
    ids: IdGenerator,
    clock: Clock,
    dispatchers: AppDispatchers,
) : GoalRepository {
    private val streams = GoalStreams(database, dispatchers)
    private val writes = GoalWrites(database, sync, ids, clock, dispatchers)
    private val content = GoalContentWrites(database, sync, ids, clock, dispatchers)

    override fun observeAll(zone: TimeZone): Flow<List<GoalData>> =
        streams.observeAll(zone)

    override fun observeLinks(goalId: String): Flow<List<GoalLink>> =
        streams.observeLinks(goalId)

    override fun observeHistory(goalId: String): Flow<List<GoalEvent>> =
        streams.observeHistory(goalId)

    override fun observeLinkOptions(): Flow<List<LinkOption>> =
        streams.observeLinkOptions()

    override suspend fun create(goal: Goal): Outcome<String> =
        writes.create(goal)

    override suspend fun updateDetails(goal: Goal, reason: String): Outcome<Unit> =
        writes.updateDetails(goal, reason)

    override suspend fun resize(goalId: String, levels: Levels, reason: String): Outcome<Unit> =
        writes.resize(goalId, levels, reason)

    override suspend fun setState(goalId: String, state: GoalState, reason: String): Outcome<Unit> =
        writes.setState(goalId, state, reason)

    override suspend fun delete(goalId: String): Outcome<Unit> =
        writes.delete(goalId)

    override suspend fun restore(goalId: String): Outcome<Unit> =
        writes.restore(goalId)

    override suspend fun addLink(goalId: String, type: LinkType, targetId: String): Outcome<Unit> =
        content.addLink(goalId, type, targetId)

    override suspend fun removeLink(linkId: String): Outcome<Unit> =
        content.removeLink(linkId)

    override suspend fun addMilestone(
        goalId: String,
        title: String,
        threshold: Double?,
        dueDate: LocalDate?,
        afterId: String?,
    ): Outcome<String> =
        content.addMilestone(goalId, title, threshold, dueDate, afterId)

    override suspend fun setMilestoneReached(milestoneId: String, reached: Boolean): Outcome<Unit> =
        content.setMilestoneReached(milestoneId, reached)

    override suspend fun deleteMilestone(milestoneId: String): Outcome<Unit> =
        content.deleteMilestone(milestoneId)

    override suspend fun restoreMilestone(milestoneId: String): Outcome<Unit> =
        content.restoreMilestone(milestoneId)

    override suspend fun addEntry(goalId: String, day: LocalDate, amount: Double, note: String): Outcome<String> =
        content.addEntry(goalId, day, amount, note)

    override suspend fun deleteEntry(entryId: String): Outcome<Unit> =
        content.deleteEntry(entryId)

    override suspend fun restoreEntry(entryId: String): Outcome<Unit> =
        content.restoreEntry(entryId)
}
