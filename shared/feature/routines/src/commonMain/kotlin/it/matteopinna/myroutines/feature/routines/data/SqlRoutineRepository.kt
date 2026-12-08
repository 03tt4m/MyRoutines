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
import it.matteopinna.myroutines.feature.routines.domain.RoutineLink
import it.matteopinna.myroutines.feature.routines.domain.RoutineRepository
import it.matteopinna.myroutines.feature.routines.domain.RoutineStep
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
    private val links = RoutineLinks(database, payloads, ids, clock, ::saveInTransaction)

    override fun observeAll(): Flow<List<Routine>> =
        combine(
            routines.selectAll().asFlow().mapToList(dispatchers.io),
            steps.selectAll().asFlow().mapToList(dispatchers.io),
            links.observeDropped(dispatchers),
        ) { rows, stepRows, dropped ->
            val byRoutine = stepRows.groupBy { it.routine_id }
            rows.map { it.toDomain(byRoutine[it.id].orEmpty(), dropped[it.id].orEmpty()) }
        }

    override fun observe(id: String): Flow<Routine?> =
        combine(
            routines.selectById(id).asFlow().mapToOneOrNull(dispatchers.io),
            steps.selectForRoutine(id).asFlow().mapToList(dispatchers.io),
            links.observeDropped(dispatchers),
        ) { row, stepRows, dropped ->
            row?.takeIf { it.deleted_at == null }?.toDomain(stepRows, dropped[id].orEmpty())
        }

    override suspend fun save(routine: Routine): Outcome<String> {
        routine.validate()?.let { return Outcome.Failure(it) }
        return database.write(dispatchers) { saveInTransaction(routine) }
    }

    override suspend fun duplicate(id: String, title: String): Outcome<String> = copy(id, title, linked = false)

    override suspend fun createLinkedCopy(id: String, title: String): Outcome<String> = copy(id, title, linked = true)

    private suspend fun copy(id: String, title: String, linked: Boolean): Outcome<String> {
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
                    // A copy has new ids, no history and no reminders; a linked one remembers its source.
                    val copies =
                        source.steps.map { step ->
                            step.copy(
                                id = RoutineStep.NEW_ID_PREFIX + step.id,
                                sourceStepId = step.id.takeIf { linked },
                            )
                        }
                    val link = RoutineLink(id, source.version).takeIf { linked }
                    saveInTransaction(source.copy(id = "", title = clean, steps = copies, link = link))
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
     * is a temporary one from the editor ([RoutineStep.NEW_ID_PREFIX]).
     */
    internal fun saveInTransaction(routine: Routine): String {
        val now = clock.now().toEpochMilliseconds()
        val existing = routine.id.takeIf { it.isNotBlank() }?.let { routines.selectById(it).executeAsOneOrNull() }
        val id = existing?.id ?: ids.newId()
        val before = existing?.toDomain(steps.selectForRoutine(id).executeAsList())
        val schedule = routine.schedule.normalized()
        val target = routine.targetMinutes?.takeIf { routine.completion.needsMinutes }?.toLong()
        val quantity = routine.targetQuantity?.takeIf { routine.completion.needsQuantity }?.toLong()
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
                completion = routine.completion.storage,
                target_minutes = target,
                weekly_target = routine.streakRules.weeklyTarget?.toLong(),
                streak_grace = routine.streakRules.grace.toLong(),
                trigger_mode = routine.trigger.storedMode(),
                trigger_conditions = routine.trigger.storedConditions(),
                target_quantity = quantity,
                quantity_unit = routine.quantityUnit.trim(),
                result_goal = routine.resultGoal.trim(),
                variant_names = VariantNames.encode(routine.variantNames),
                schedule_history = schedule.storedPast(),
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
                completion = routine.completion.storage,
                targetMinutes = target,
                weeklyTarget = routine.streakRules.weeklyTarget?.toLong(),
                streakGrace = routine.streakRules.grace.toLong(),
                triggerMode = routine.trigger.storedMode(),
                triggerConditions = routine.trigger.storedConditions(),
                targetQuantity = quantity,
                quantityUnit = routine.quantityUnit.trim(),
                resultGoal = routine.resultGoal.trim(),
                variantNames = VariantNames.encode(routine.variantNames),
                scheduleHistory = schedule.storedPast(),
                updatedAt = now,
                id = id,
            )
        }
        links.write(id, routine.link)
        payloads.record(routines.selectById(id).executeAsOne())
        stepWriter.save(id, routine.steps, now)
        links.rememberDropped(id, routine.link)
        if (before != null) links.sourceSaved(before)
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
}
