package it.matteopinna.myroutines.feature.goals.data

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import it.matteopinna.myroutines.core.coroutines.AppDispatchers
import it.matteopinna.myroutines.core.error.AppError
import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.core.id.IdGenerator
import it.matteopinna.myroutines.core.time.localDate
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import it.matteopinna.myroutines.database.write
import it.matteopinna.myroutines.feature.goals.domain.Goal
import it.matteopinna.myroutines.feature.goals.domain.GoalData
import it.matteopinna.myroutines.feature.goals.domain.GoalEvent
import it.matteopinna.myroutines.feature.goals.domain.GoalEventKind
import it.matteopinna.myroutines.feature.goals.domain.GoalFacts
import it.matteopinna.myroutines.feature.goals.domain.GoalKind
import it.matteopinna.myroutines.feature.goals.domain.GoalLink
import it.matteopinna.myroutines.feature.goals.domain.GoalPeriod
import it.matteopinna.myroutines.feature.goals.domain.GoalRepository
import it.matteopinna.myroutines.feature.goals.domain.GoalState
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
import kotlinx.coroutines.withContext
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlin.time.Clock
import kotlin.time.Instant
import it.matteopinna.myroutines.database.Goal as GoalRow

private const val MS_PER_MINUTE = 60_000.0

@OptIn(ExperimentalCoroutinesApi::class)
internal class SqlGoalRepository(
    private val database: MyRoutinesDatabase,
    private val sync: GoalSync,
    private val ids: IdGenerator,
    private val clock: Clock,
    private val dispatchers: AppDispatchers,
) : GoalRepository {
    private val goals = database.goalQueries
    private val links = database.goalLinkQueries
    private val milestones = database.goalMilestoneQueries
    private val entries = database.goalEntryQueries
    private val events = database.goalEventQueries

    override fun observeAll(zone: TimeZone): Flow<List<GoalData>> {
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
                goals
                    .selectLinkedActivity(from) { goalId, _, startedAt, durationMs ->
                        goalId to
                            LoggedTime(
                                Instant.fromEpochMilliseconds(startedAt).localDate(zone),
                                durationMs / MS_PER_MINUTE,
                            )
                    }.asFlow()
                    .mapToList(dispatchers.io),
                goals
                    .selectLinkedTasks { goalId, id, completedAt ->
                        goalId to LinkedTask(id, completedAt?.let { Instant.fromEpochMilliseconds(it).localDate(zone) })
                    }.asFlow()
                    .mapToList(dispatchers.io),
            ) { activity, tasks ->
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
                // Subgoals go one level deep, so attaching them once is enough.
                val byParent = own.filter { it.goal.parentId != null }.groupBy { it.goal.parentId }
                own.map {
                    if (it.goal.kind ==
                        GoalKind.COMPOUND
                    ) {
                        it.copy(subgoals = byParent[it.goal.id].orEmpty())
                    } else {
                        it
                    }
                }
            }
        }
    }

    override fun observeLinks(goalId: String): Flow<List<GoalLink>> =
        links
            .selectForGoal(
                goalId,
            ) { id, type, targetId, title -> GoalLink(id, LinkType.fromStorage(type), targetId, title) }
            .asFlow()
            .mapToList(dispatchers.io)

    override fun observeHistory(goalId: String): Flow<List<GoalEvent>> =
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

    override fun observeLinkOptions(): Flow<List<LinkOption>> =
        goals
            .selectLinkOptions { type, id, title -> LinkOption(LinkType.fromStorage(type), id, title) }
            .asFlow()
            .mapToList(dispatchers.io)

    override suspend fun create(goal: Goal): Outcome<String> {
        (goal.validate() ?: parentError(goal))?.let { return Outcome.Failure(it) }
        return database.write(dispatchers) {
            val id = ids.newId()
            val now = now()
            val levels = goal.levels
            goals.insert(
                id = id,
                title = goal.title.trim(),
                notes = goal.notes,
                kind = goal.kind.name,
                unit = goal.unit.trim(),
                period = goal.period.name,
                start_date = goal.startDate.toString(),
                due_date = goal.dueDate?.toString(),
                minimum_value = levels.minimum,
                target_value = levels.target,
                ideal_value = levels.ideal,
                original_minimum = levels.minimum,
                original_target = levels.target,
                original_ideal = levels.ideal,
                state = GoalState.ACTIVE.name,
                color = goal.color.toLong(),
                position = goals.maxPosition().executeAsOne() + 1,
                created_at = now,
                updated_at = now,
                parent_id = goal.parentId,
                start_value = goal.startValue,
            )
            sync.goal(id)
            id
        }
    }

    override suspend fun updateDetails(goal: Goal, reason: String): Outcome<Unit> {
        (goal.validate() ?: parentError(goal))?.let { return Outcome.Failure(it) }
        return writeGoal(goal.id) { row, now ->
            goals.updateDetails(
                title = goal.title.trim(),
                notes = goal.notes,
                unit = goal.unit.trim(),
                startDate = goal.startDate.toString(),
                dueDate = goal.dueDate?.toString(),
                color = goal.color.toLong(),
                parentId = goal.parentId,
                startValue = goal.startValue,
                updatedAt = now,
                id = row.id,
            )
            if (row.due_date != goal.dueDate?.toString()) {
                addEvent(
                    row.id,
                    GoalEventKind.RESCHEDULED,
                    now,
                    reason,
                    oldDue = row.due_date,
                    newDue = goal.dueDate?.toString(),
                )
            }
        }
    }

    override suspend fun resize(goalId: String, levels: Levels, reason: String): Outcome<Unit> {
        levels.validate()?.let { return Outcome.Failure(it) }
        return writeGoal(goalId) { row, now ->
            val old = Levels(row.minimum_value, row.target_value, row.ideal_value)
            if (old == levels) return@writeGoal
            if (GoalKind.fromStorage(row.kind) == GoalKind.COMPLETION && levels.target > Goal.PERCENT) {
                throw ValidationException(
                    AppError.Validation(
                        "target",
                        "Completion is at most 100%",
                        AppError.Validation.Reason.OUT_OF_RANGE,
                    ),
                )
            }
            goals.updateLevels(levels.minimum, levels.target, levels.ideal, now, goalId)
            addEvent(goalId, GoalEventKind.RESIZED, now, reason, old = old, new = levels)
        }
    }

    override suspend fun setState(goalId: String, state: GoalState, reason: String): Outcome<Unit> =
        writeGoal(goalId) { row, now ->
            val kind = GoalEventKind.forState(GoalState.fromStorage(row.state), state) ?: return@writeGoal
            goals.updateState(state.name, reason.trim(), now, goalId)
            addEvent(goalId, kind, now, reason)
        }

    override suspend fun delete(goalId: String): Outcome<Unit> =
        writeGoal(goalId) { _, now -> goals.setDeleted(now, now, goalId) }

    override suspend fun restore(goalId: String): Outcome<Unit> =
        writeGoal(goalId) { _, now -> goals.restore(now, goalId) }

    override suspend fun addLink(goalId: String, type: LinkType, targetId: String): Outcome<Unit> =
        database.write(dispatchers) {
            val now = now()
            val existing = links.selectExisting(goalId, type.name, targetId).executeAsOneOrNull()
            when {
                existing == null -> {
                    val id = ids.newId()
                    links.insert(id, goalId, type.name, targetId, now, now)
                    sync.link(id)
                }

                existing.deleted_at != null -> {
                    links.restore(now, existing.id)
                    sync.link(existing.id)
                }

                else -> {
                    Unit
                }
            }
        }

    override suspend fun removeLink(linkId: String): Outcome<Unit> =
        database.write(dispatchers) {
            val now = now()
            links.setDeleted(now, now, linkId)
            sync.link(linkId)
        }

    override suspend fun addMilestone(
        goalId: String,
        title: String,
        threshold: Double?,
        dueDate: LocalDate?,
    ): Outcome<String> {
        if (title.isBlank()) {
            return Outcome.Failure(
                AppError.Validation("title", "A milestone needs a title", AppError.Validation.Reason.MISSING_TEXT),
            )
        }
        if (threshold != null && threshold <= 0) {
            return Outcome.Failure(
                AppError.Validation(
                    "threshold",
                    "The threshold must be positive",
                    AppError.Validation.Reason.OUT_OF_RANGE,
                ),
            )
        }
        return database.write(dispatchers) {
            val id = ids.newId()
            val now = now()
            val position = milestones.maxPosition(goalId).executeAsOne() + 1
            milestones.insert(id, goalId, title.trim(), threshold, dueDate?.toString(), position, now, now)
            sync.milestone(id)
            id
        }
    }

    override suspend fun setMilestoneReached(milestoneId: String, reached: Boolean): Outcome<Unit> =
        database.write(dispatchers) {
            val now = now()
            milestones.setReached(if (reached) now else null, now, milestoneId)
            sync.milestone(milestoneId)
        }

    override suspend fun deleteMilestone(milestoneId: String): Outcome<Unit> =
        database.write(dispatchers) {
            val now = now()
            milestones.setDeleted(now, now, milestoneId)
            sync.milestone(milestoneId)
        }

    override suspend fun restoreMilestone(milestoneId: String): Outcome<Unit> =
        database.write(dispatchers) {
            milestones.restore(now(), milestoneId)
            sync.milestone(milestoneId)
        }

    override suspend fun addEntry(
        goalId: String,
        day: LocalDate,
        amount: Double,
        note: String,
    ): Outcome<String> {
        if (amount == 0.0 ||
            amount.isNaN()
        ) {
            return Outcome.Failure(
                AppError.Validation("amount", "Nothing to add", AppError.Validation.Reason.MISSING_TEXT),
            )
        }
        return database.write(dispatchers) {
            val id = ids.newId()
            val now = now()
            entries.insert(id, goalId, day.toString(), amount, note.trim(), now, now)
            sync.entry(id)
            id
        }
    }

    override suspend fun deleteEntry(entryId: String): Outcome<Unit> =
        database.write(dispatchers) {
            val now = now()
            entries.setDeleted(now, now, entryId)
            sync.entry(entryId)
        }

    override suspend fun restoreEntry(entryId: String): Outcome<Unit> =
        database.write(dispatchers) {
            entries.restore(now(), entryId)
            sync.entry(entryId)
        }

    /** Runs [change] on an existing goal in one transaction, then queues the goal for sync. */
    private suspend fun writeGoal(goalId: String, change: (GoalRow, Long) -> Unit): Outcome<Unit> {
        val outcome =
            database.write(dispatchers) {
                val row = goals.selectById(goalId).executeAsOneOrNull() ?: throw MissingGoal(goalId)
                change(row, now())
                sync.goal(goalId)
            }
        return outcome.unwrapTyped()
    }

    private fun addEvent(
        goalId: String,
        kind: GoalEventKind,
        now: Long,
        reason: String,
        old: Levels? = null,
        new: Levels? = null,
        oldDue: String? = null,
        newDue: String? = null,
    ) {
        val id = ids.newId()
        events.insert(
            id = id,
            goal_id = goalId,
            kind = kind.name,
            old_minimum = old?.minimum,
            old_target = old?.target,
            old_ideal = old?.ideal,
            new_minimum = new?.minimum,
            new_target = new?.target,
            new_ideal = new?.ideal,
            old_due_date = oldDue,
            new_due_date = newDue,
            reason = reason.trim(),
            happened_at = now,
        )
        sync.event(id)
    }

    /** A subgoal belongs to a compound goal that is not itself a subgoal, and never to itself. */
    private suspend fun parentError(goal: Goal): AppError.Validation? {
        val parentId = goal.parentId ?: return null
        val parent = withContext(dispatchers.io) { goals.selectById(parentId).executeAsOneOrNull() }
        val valid =
            parent != null && parent.id != goal.id && parent.deleted_at == null &&
                GoalKind.fromStorage(parent.kind) == GoalKind.COMPOUND && parent.parent_id == null
        return if (valid) {
            null
        } else {
            AppError.Validation(
                "parentId",
                "Not a compound goal",
                AppError.Validation.Reason.INVALID,
            )
        }
    }

    private fun now(): Long = clock.now().toEpochMilliseconds()

    private class Base(
        val goals: List<GoalRow>,
        val milestones: List<Milestone>,
        val entries: List<ManualEntry>,
        val linkCounts: Map<String, Int>,
    )
}

/** Thrown inside a transaction to roll it back with a typed error. */
private class ValidationException(
    val error: AppError,
) : RuntimeException(error.message)

private class MissingGoal(
    val id: String,
) : RuntimeException("goal $id not found")

/** `write` wraps every exception as a storage error: recover the typed ones thrown on purpose. */
private fun Outcome<Unit>.unwrapTyped(): Outcome<Unit> {
    if (this !is Outcome.Failure) return this
    val cause = (error as? AppError.Storage)?.cause
    return when (cause) {
        is ValidationException -> Outcome.Failure(cause.error)
        is MissingGoal -> Outcome.Failure(AppError.NotFound("goal", cause.id))
        else -> this
    }
}

private fun GoalRow.toDomain(): Goal =
    Goal(
        id = id,
        title = title,
        kind = GoalKind.fromStorage(kind),
        levels = Levels(minimum_value, target_value, ideal_value),
        startDate = LocalDate.parse(start_date),
        period = GoalPeriod.fromStorage(period),
        dueDate = due_date?.let(LocalDate::parse),
        unit = unit,
        notes = notes,
        original = Levels(original_minimum, original_target, original_ideal),
        state = GoalState.fromStorage(state),
        stateReason = state_reason,
        color = color.toInt(),
        parentId = parent_id,
        startValue = start_value,
    )

@Suppress("LongParameterList", "UNUSED_PARAMETER")
private fun toMilestone(
    id: String,
    goalId: String,
    title: String,
    threshold: Double?,
    dueDate: String?,
    reachedAt: Long?,
    position: Long,
    createdAt: Long,
    updatedAt: Long,
    deletedAt: Long?,
    version: Long,
): Milestone =
    Milestone(
        id = id,
        goalId = goalId,
        title = title,
        threshold = threshold,
        dueDate = dueDate?.let(LocalDate::parse),
        reachedAt = reachedAt?.let(Instant::fromEpochMilliseconds),
    )

@Suppress("LongParameterList", "UNUSED_PARAMETER")
private fun toEntry(
    id: String,
    goalId: String,
    day: String,
    amount: Double,
    note: String,
    createdAt: Long,
    updatedAt: Long,
    deletedAt: Long?,
    version: Long,
): ManualEntry = ManualEntry(id, goalId, LocalDate.parse(day), amount, note)
