package it.matteopinna.myroutines.feature.routines.data

import it.matteopinna.myroutines.core.id.IdGenerator
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import it.matteopinna.myroutines.database.toLong
import it.matteopinna.myroutines.feature.routines.domain.Requirement
import it.matteopinna.myroutines.feature.routines.domain.RoutineStep
import it.matteopinna.myroutines.feature.routines.domain.Variant

/** Writes the steps of a routine template inside the caller's transaction. */
internal class RoutineStepWriter(
    database: MyRoutinesDatabase,
    private val payloads: RoutinePayloads,
    private val ids: IdGenerator,
) {
    private val steps = database.routineStepQueries

    private fun RoutineStep.storedCondition(): String =
        if (requirement == Requirement.CONDITIONAL) condition.storedConditions() else ""

    /** Updates only the steps that changed, so sync sends no more than needed. */
    fun save(routineId: String, wanted: List<RoutineStep>, now: Long) {
        val current = steps.selectForRoutine(routineId).executeAsList().associateBy { it.id }
        val keptIds = mutableSetOf<String>()
        wanted.forEachIndexed { index, step ->
            val row = current[step.id]
            val stepId: String
            if (row == null) {
                stepId =
                    if (step.id.isBlank() ||
                        step.id.startsWith(RoutineStep.NEW_ID_PREFIX)
                    ) {
                        ids.newId()
                    } else {
                        step.id
                    }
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
                    source_step_id = step.sourceStepId,
                    condition = step.storedCondition(),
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
                    sourceStepId = step.sourceStepId,
                    condition = step.storedCondition(),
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
}
