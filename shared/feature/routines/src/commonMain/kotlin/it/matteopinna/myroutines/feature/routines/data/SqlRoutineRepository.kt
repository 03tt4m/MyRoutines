package it.matteopinna.myroutines.feature.routines.data

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import app.cash.sqldelight.coroutines.mapToOneOrNull
import it.matteopinna.myroutines.core.coroutines.AppDispatchers
import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.core.id.IdGenerator
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import it.matteopinna.myroutines.database.Routine_step
import it.matteopinna.myroutines.database.write
import it.matteopinna.myroutines.feature.routines.domain.Requirement
import it.matteopinna.myroutines.feature.routines.domain.Routine
import it.matteopinna.myroutines.feature.routines.domain.RoutineKind
import it.matteopinna.myroutines.feature.routines.domain.RoutineRepository
import it.matteopinna.myroutines.feature.routines.domain.RoutineStep
import it.matteopinna.myroutines.feature.routines.domain.Variant
import it.matteopinna.myroutines.feature.routines.domain.daysFromBits
import it.matteopinna.myroutines.feature.routines.domain.toBits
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
        return database.write(dispatchers) {
            val now = clock.now().toEpochMilliseconds()
            val existing = routine.id.takeIf { it.isNotBlank() }?.let { routines.selectById(it).executeAsOneOrNull() }
            val id = existing?.id ?: ids.newId()
            if (existing == null) {
                routines.insert(
                    id = id,
                    title = routine.title.trim(),
                    kind = routine.kind.name,
                    notes = routine.notes,
                    days = routine.days.toBits().toLong(),
                    preferred_minute = routine.preferredTime?.minuteOfDay(),
                    default_variant = routine.defaultVariant.name,
                    position = routines.maxPosition().executeAsOne() + 1,
                    created_at = now,
                    updated_at = now,
                )
            } else {
                routines.update(
                    title = routine.title.trim(),
                    kind = routine.kind.name,
                    notes = routine.notes,
                    days = routine.days.toBits().toLong(),
                    preferredMinute = routine.preferredTime?.minuteOfDay(),
                    defaultVariant = routine.defaultVariant.name,
                    updatedAt = now,
                    id = id,
                )
            }
            payloads.record(routines.selectById(id).executeAsOne())
            saveSteps(id, routine.steps, now)
            id
        }
    }

    /** Updates only the steps that changed, so sync sends no more than needed. */
    private fun saveSteps(routineId: String, wanted: List<RoutineStep>, now: Long) {
        val current = steps.selectForRoutine(routineId).executeAsList().associateBy { it.id }
        wanted.forEachIndexed { index, step ->
            val row = current[step.id]
            val stepId: String
            if (row == null) {
                stepId = ids.newId()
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
        val kept = wanted.map { it.id }.toSet()
        current.values.filter { it.id !in kept }.forEach { removed ->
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

private fun RoutineRow.toDomain(stepRows: List<Routine_step>) =
    Routine(
        id = id,
        title = title,
        kind = RoutineKind.fromStorage(kind),
        notes = notes,
        days = daysFromBits(days.toInt()),
        preferredTime = preferred_minute?.let { LocalTime(it.toInt() / 60, it.toInt() % 60) },
        defaultVariant = Variant.fromStorage(default_variant),
        steps = stepRows.map { it.toDomain() },
    )
