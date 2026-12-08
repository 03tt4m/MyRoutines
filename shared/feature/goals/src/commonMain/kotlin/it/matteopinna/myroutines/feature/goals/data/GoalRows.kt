package it.matteopinna.myroutines.feature.goals.data

import it.matteopinna.myroutines.core.error.AppError
import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.feature.goals.domain.Goal
import it.matteopinna.myroutines.feature.goals.domain.GoalKind
import it.matteopinna.myroutines.feature.goals.domain.GoalPeriod
import it.matteopinna.myroutines.feature.goals.domain.GoalState
import it.matteopinna.myroutines.feature.goals.domain.Levels
import it.matteopinna.myroutines.feature.goals.domain.ManualEntry
import it.matteopinna.myroutines.feature.goals.domain.Milestone
import it.matteopinna.myroutines.feature.goals.domain.RuleNode
import kotlinx.datetime.LocalDate
import kotlin.time.Instant
import it.matteopinna.myroutines.database.Goal as GoalRow

/** Thrown inside a transaction to roll it back with a typed error. */
internal class ValidationException(
    val error: AppError,
) : RuntimeException(error.message)

internal class MissingGoal(
    val id: String,
) : RuntimeException("goal $id not found")

/** `write` wraps every exception as a storage error: recover the typed ones thrown on purpose. */
internal fun Outcome<Unit>.unwrapTyped(): Outcome<Unit> {
    if (this !is Outcome.Failure) return this
    val cause = (error as? AppError.Storage)?.cause
    return when (cause) {
        is ValidationException -> Outcome.Failure(cause.error)
        is MissingGoal -> Outcome.Failure(AppError.NotFound("goal", cause.id))
        else -> this
    }
}

internal fun GoalRow.toDomain(): Goal =
    Goal(
        id = id,
        title = title,
        kind = GoalKind.fromStorage(kind),
        levels = Levels(minimum_value, target_value, ideal_value, bonus_value, maximum_value),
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
        rules = RuleNode.decode(rules),
    )

@Suppress("LongParameterList", "UNUSED_PARAMETER")
internal fun toMilestone(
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
    afterId: String?,
): Milestone =
    Milestone(
        id = id,
        goalId = goalId,
        title = title,
        threshold = threshold,
        dueDate = dueDate?.let(LocalDate::parse),
        reachedAt = reachedAt?.let(Instant::fromEpochMilliseconds),
        afterId = afterId,
    )

@Suppress("LongParameterList", "UNUSED_PARAMETER")
internal fun toEntry(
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
