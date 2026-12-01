package it.matteopinna.myroutines.feature.routines.data

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import app.cash.sqldelight.coroutines.mapToOneOrNull
import it.matteopinna.myroutines.core.coroutines.AppDispatchers
import it.matteopinna.myroutines.core.error.AppError
import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.core.id.IdGenerator
import it.matteopinna.myroutines.core.routine.RoutineSchedule
import it.matteopinna.myroutines.core.routine.RoutineTrigger
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import it.matteopinna.myroutines.database.Routine_step
import it.matteopinna.myroutines.database.write
import it.matteopinna.myroutines.feature.routines.domain.CompletionRule
import it.matteopinna.myroutines.feature.routines.domain.Requirement
import it.matteopinna.myroutines.feature.routines.domain.Routine
import it.matteopinna.myroutines.feature.routines.domain.RoutineKind
import it.matteopinna.myroutines.feature.routines.domain.RoutineRepository
import it.matteopinna.myroutines.feature.routines.domain.RoutineStep
import it.matteopinna.myroutines.feature.routines.domain.StreakRules
import it.matteopinna.myroutines.feature.routines.domain.Variant
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.datetime.LocalTime
import kotlin.time.Clock
import it.matteopinna.myroutines.database.Routine as RoutineRow

internal class SqlRoutineRepository(
    private val database: MyRoutinesDatabase,
    private val payloads: RoutinePayloads,
    private val ids: IdGenerator,
    private val clock: Clock,
    private val dispatchers: AppDispatchers,
) : RoutineRepository {
    private val routines = database.routineQueries
    private val steps = database.routineStepQueries

    override fun observeAll(): Flow<List<Routine>> =
        combine(
            routines.selectAll().asFlow().mapToList(dispatchers.io),
            steps.selectAll().asFlow().mapToList(dispatchers.io),
        ) { rows, stepRows ->
            val byRoutine = stepRows.groupBy { it.routine_id }
            rows.map { it.toDomain(byRoutine[it.id].orEmpty()) }
        }

    override fun observe(id: String): Flow<Routine?> =
        combine(
            routines.selectById(id).asFlow().mapToOneOrNull(dispatchers.io),
            steps.selectForRoutine(id).asFlow().mapToList(dispatchers.io),
        ) { row, stepRows -> row?.takeIf { it.deleted_at == null }?.toDomain(stepRows) }

    override suspend fun save(routine: Routine): Outcome<String> {
        routine.validate()?.let { return Outcome.Failure(it) }
        return database.write(dispatchers) { saveInTransaction(routine) }
    }

    override suspend fun duplicate(id: String, title: String): Outcome<String> {
        val clean = title.trim()
        if (clean.isEmpty()) {
            return Outcome.Failure(
                AppError.Validation("title", "Title is empty", AppError.Validation.Reason.MISSING_TEXT),
            )
        }
        val outcome =
            database.write(dispatchers) {
                val row = routines.selectById(id).executeAsOneOrNull()?.takeIf { it.deleted_at == null }
                row?.let {
                    val source = it.toDomain(steps.selectForRoutine(id).executeAsList())
                    // An independent copy (spec §4 Types and templates): new ids, no history, no reminders.
                    val copies = source.steps.map { step -> step.copy(id = NEW_STEP_PREFIX + step.id) }
                    saveInTransaction(source.copy(id = "", title = clean, steps = copies))
                }
            }
        return when (outcome) {
            is Outcome.Success -> {
                outcome.value?.let { Outcome.Success(it) } ?: Outcome.Failure(AppError.NotFound("routine", id))
            }

            is Outcome.Failure -> {
                outcome
            }
        }
    }

    /**
     * Writes the template inside the caller's transaction and returns its id. A step whose id the
     * routine does not have yet is created: with that id when it is a real one, with a new id when it
     * is a temporary one from the editor ([NEW_STEP_PREFIX]).
     */
    internal fun saveInTransaction(routine: Routine): String {
        val now = clock.now().toEpochMilliseconds()
        val existing = routine.id.takeIf { it.isNotBlank() }?.let { routines.selectById(it).executeAsOneOrNull() }
        val id = existing?.id ?: ids.newId()
        val schedule = routine.schedule.normalized()
        val target = routine.targetMinutes?.takeIf { routine.completion.needsMinutes }?.toLong()
        if (existing == null) {
            routines.insert(
                id = id,
                title = routine.title.trim(),
                kind = routine.kind.name,
                notes = routine.notes,
                days = schedule.storedDays().toLong(),
                preferred_minute = routine.preferredTime?.minuteOfDay(),
                default_variant = routine.defaultVariant.name,
                position = routines.maxPosition().executeAsOne() + 1,
                created_at = now,
                updated_at = now,
                repeat_unit = schedule.unit.name,
                repeat_interval = schedule.interval.toLong(),
                anchor_day = schedule.anchor?.toString(),
                excluded_dates = schedule.storedExcluded(),
                completion = routine.completion.name,
                target_minutes = target,
                weekly_target = routine.streakRules.weeklyTarget?.toLong(),
                streak_grace = routine.streakRules.grace.toLong(),
                trigger_mode = routine.trigger.storedMode(),
                trigger_conditions = routine.trigger.storedConditions(),
            )
        } else {
            routines.update(
                title = routine.title.trim(),
                kind = routine.kind.name,
                notes = routine.notes,
                days = schedule.storedDays().toLong(),
                preferredMinute = routine.preferredTime?.minuteOfDay(),
                defaultVariant = routine.defaultVariant.name,
                repeatUnit = schedule.unit.name,
                repeatInterval = schedule.interval.toLong(),
                anchorDay = schedule.anchor?.toString(),
                excludedDates = schedule.storedExcluded(),
                completion = routine.completion.name,
                targetMinutes = target,
                weeklyTarget = routine.streakRules.weeklyTarget?.toLong(),
                streakGrace = routine.streakRules.grace.toLong(),
                triggerMode = routine.trigger.storedMode(),
                triggerConditions = routine.trigger.storedConditions(),
                updatedAt = now,
                id = id,
            )
        }
        payloads.record(routines.selectById(id).executeAsOne())
        saveSteps(id, routine.steps, now)
        return id
    }

    /** Updates only the steps that changed, so sync sends no more than needed. */
    private fun saveSteps(routineId: String, wanted: List<RoutineStep>, now: Long) {
        val current = steps.selectForRoutine(routineId).executeAsList().associateBy { it.id }
        val keptIds = mutableSetOf<String>()
        wanted.forEachIndexed { index, step ->
            val row = current[step.id]
            val stepId: String
            if (row == null) {
                stepId = if (step.id.isBlank() || step.id.startsWith(NEW_STEP_PREFIX)) ids.newId() else step.id
                steps.insert(
                    id = stepId,
                    routine_id = routineId,
                    title = step.title.trim(),
                    is_phase = step.isPhase.toLong(),
                    requirement = step.requirement.name,
                    minutes = step.minutes?.toLong(),
                    variants = Variant.toBits(step.variants).toLong(),
                    position = index.toLong(),
                    created_at = now,
                    updated_at = now,
                )
            } else {
                stepId = row.id
                keptIds += stepId
                if (row.toDomain() == step.copy(title = step.title.trim()) &&
                    row.position == index.toLong()
                ) {
                    return@forEachIndexed
                }
                steps.update(
                    title = step.title.trim(),
                    isPhase = step.isPhase.toLong(),
                    requirement = step.requirement.name,
                    minutes = step.minutes?.toLong(),
                    variants = Variant.toBits(step.variants).toLong(),
                    position = index.toLong(),
                    updatedAt = now,
                    id = stepId,
                )
            }
            payloads.record(steps.selectById(stepId).executeAsOne())
        }
        current.values.filter { it.id !in keptIds }.forEach { removed ->
            steps.setDeleted(deletedAt = now, updatedAt = now, id = removed.id)
            payloads.record(steps.selectById(removed.id).executeAsOne())
        }
    }

    override suspend fun delete(id: String): Outcome<Unit> =
        database.write(dispatchers) {
            val now = clock.now().toEpochMilliseconds()
            routines.setDeleted(deletedAt = now, updatedAt = now, id = id)
            routines.selectById(id).executeAsOneOrNull()?.let { payloads.record(it) }
        }

    override suspend fun restore(id: String): Outcome<Unit> =
        database.write(dispatchers) {
            routines.setDeleted(deletedAt = null, updatedAt = clock.now().toEpochMilliseconds(), id = id)
            routines.selectById(id).executeAsOneOrNull()?.let { payloads.record(it) }
        }

    companion object {
        /** Prefix of the temporary ids the editor gives to steps not saved yet. */
        const val NEW_STEP_PREFIX = "new-"
    }
}

private fun Boolean.toLong(): Long = if (this) 1L else 0L

private fun LocalTime.minuteOfDay(): Long = (hour * 60 + minute).toLong()

internal fun Routine_step.toDomain() =
    RoutineStep(
        id = id,
        title = title,
        isPhase = is_phase != 0L,
        requirement = Requirement.fromStorage(requirement),
        minutes = minutes?.toInt(),
        variants = Variant.fromBits(variants.toInt()),
    )

internal fun RoutineRow.toDomain(stepRows: List<Routine_step>) =
    Routine(
        id = id,
        title = title,
        kind = RoutineKind.fromStorage(kind),
        notes = notes,
        schedule = RoutineSchedule.fromStorage(days, repeat_unit, repeat_interval, anchor_day, excluded_dates),
        preferredTime = preferred_minute?.let { LocalTime(it.toInt() / 60, it.toInt() % 60) },
        defaultVariant = Variant.fromStorage(default_variant),
        steps = stepRows.map { it.toDomain() },
        completion = CompletionRule.fromStorage(completion),
        targetMinutes = target_minutes?.toInt(),
        streakRules = StreakRules(streak_grace.toInt().coerceAtLeast(0), weekly_target?.toInt()),
        trigger = RoutineTrigger.fromStorage(trigger_mode, trigger_conditions),
        version = version,
    )
