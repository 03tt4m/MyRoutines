package it.matteopinna.myroutines.feature.routines.data

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import app.cash.sqldelight.coroutines.mapToOneOrNull
import it.matteopinna.myroutines.core.coroutines.AppDispatchers
import it.matteopinna.myroutines.core.error.AppError
import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.core.id.IdGenerator
import it.matteopinna.myroutines.core.time.minuteOfDay
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import it.matteopinna.myroutines.database.toLong
import it.matteopinna.myroutines.database.write
import it.matteopinna.myroutines.feature.routines.domain.Routine
import it.matteopinna.myroutines.feature.routines.domain.RoutineRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlin.time.Clock

internal class SqlRoutineRepository(
    private val database: MyRoutinesDatabase,
    private val payloads: RoutinePayloads,
    private val ids: IdGenerator,
    private val clock: Clock,
    private val dispatchers: AppDispatchers,
) : RoutineRepository {
    private val routines = database.routineQueries
    private val steps = database.routineStepQueries
    private val stepWriter = RoutineStepWriter(database, payloads, ids)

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
                preferred_minute = routine.preferredTime?.minuteOfDay()?.toLong(),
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
                preferredMinute = routine.preferredTime?.minuteOfDay()?.toLong(),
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
        stepWriter.save(id, routine.steps, now)
        return id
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
