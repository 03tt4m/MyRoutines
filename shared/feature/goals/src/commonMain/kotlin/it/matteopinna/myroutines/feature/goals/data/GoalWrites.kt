package it.matteopinna.myroutines.feature.goals.data

import it.matteopinna.myroutines.core.coroutines.AppDispatchers
import it.matteopinna.myroutines.core.error.AppError
import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.core.id.IdGenerator
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import it.matteopinna.myroutines.database.write
import it.matteopinna.myroutines.feature.goals.domain.Goal
import it.matteopinna.myroutines.feature.goals.domain.GoalEventKind
import it.matteopinna.myroutines.feature.goals.domain.GoalKind
import it.matteopinna.myroutines.feature.goals.domain.GoalState
import it.matteopinna.myroutines.feature.goals.domain.Levels
import kotlinx.coroutines.withContext
import kotlin.time.Clock
import it.matteopinna.myroutines.database.Goal as GoalRow

/** Creating and changing goals; every deadline, size and state change leaves an event in the history. */
internal class GoalWrites(
    private val database: MyRoutinesDatabase,
    private val sync: GoalSync,
    private val ids: IdGenerator,
    private val clock: Clock,
    private val dispatchers: AppDispatchers,
) {
    private val goals = database.goalQueries
    private val events = database.goalEventQueries
    private val nesting = GoalNesting(database, dispatchers)

    suspend fun create(goal: Goal): Outcome<String> {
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
            goals.setExtraLevels(levels.bonus, levels.maximum, id)
            goals.setRules(goal.rules?.encode().orEmpty(), id)
            sync.goal(id)
            id
        }
    }

    suspend fun updateDetails(goal: Goal, reason: String): Outcome<Unit> {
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
                kind = goal.kind.name,
                period = goal.period.name,
                rules = goal.rules?.encode().orEmpty(),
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

    suspend fun resize(goalId: String, levels: Levels, reason: String): Outcome<Unit> {
        levels.validate()?.let { return Outcome.Failure(it) }
        return writeGoal(goalId) { row, now ->
            val old = Levels(row.minimum_value, row.target_value, row.ideal_value, row.bonus_value, row.maximum_value)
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
            goals.setExtraLevels(levels.bonus, levels.maximum, goalId)
            addEvent(goalId, GoalEventKind.RESIZED, now, reason, old = old, new = levels)
        }
    }

    suspend fun setState(goalId: String, state: GoalState, reason: String): Outcome<Unit> =
        writeGoal(goalId) { row, now ->
            val kind = GoalEventKind.forState(GoalState.fromStorage(row.state), state) ?: return@writeGoal
            goals.updateState(state.name, reason.trim(), now, goalId)
            addEvent(goalId, kind, now, reason)
        }

    suspend fun delete(goalId: String): Outcome<Unit> =
        writeGoal(goalId) { _, now -> goals.setDeleted(now, now, goalId) }

    suspend fun restore(goalId: String): Outcome<Unit> =
        writeGoal(goalId) { _, now -> goals.restore(now, goalId) }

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
                GoalKind.fromStorage(parent.kind) == GoalKind.COMPOUND && nesting.fitsUnder(goal, parent.id)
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
}
