package it.matteopinna.myroutines.feature.routines.data

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import it.matteopinna.myroutines.core.coroutines.AppDispatchers
import it.matteopinna.myroutines.core.id.IdGenerator
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import it.matteopinna.myroutines.feature.routines.domain.LinkMode
import it.matteopinna.myroutines.feature.routines.domain.LinkedSteps
import it.matteopinna.myroutines.feature.routines.domain.Requirement
import it.matteopinna.myroutines.feature.routines.domain.Routine
import it.matteopinna.myroutines.feature.routines.domain.RoutineLink
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlin.time.Clock

/** The linked copies of routines (ADR 0022). Writes run inside the caller's transaction. */
internal class RoutineLinks(
    private val database: MyRoutinesDatabase,
    private val payloads: RoutinePayloads,
    private val ids: IdGenerator,
    private val clock: Clock,
    private val save: (Routine) -> String,
) {
    private val routines = database.routineQueries
    private val steps = database.routineStepQueries

    /** Routine id to the source steps it dropped. */
    fun observeDropped(dispatchers: AppDispatchers): Flow<Map<String, Set<String>>> =
        steps.selectDroppedSources().asFlow().mapToList(dispatchers.io).map { rows ->
            rows.groupBy({ it.routine_id }, { it.source_step_id.orEmpty() }).mapValues { it.value.toSet() }
        }

    fun write(routineId: String, link: RoutineLink?) =
        routines.setLink(
            sourceId = link?.sourceId,
            sourceVersion = link?.sourceVersion,
            linkMode = link?.mode?.name.orEmpty(),
            id = routineId,
        )

    /**
     * A step of the source dropped before the copy ever had a row for it still leaves a removed row,
     * which is what keeps it out at the next update, on every device.
     */
    fun rememberDropped(routineId: String, link: RoutineLink?) {
        if (link == null || link.dropped.isEmpty()) return
        val known =
            steps
                .selectKnownSources(routineId)
                .executeAsList()
                .map { it.toString() }
                .toSet()
        val now = clock.now().toEpochMilliseconds()
        link.dropped.filterNot { it in known }.forEach { source ->
            val id = ids.newId()
            steps.insert(
                id = id,
                routine_id = routineId,
                title = "",
                is_phase = 0,
                requirement = Requirement.OPTIONAL.name,
                minutes = null,
                variants = 0,
                position = 0,
                created_at = now,
                updated_at = now,
                source_step_id = source,
                condition = "",
            )
            steps.setDeleted(deletedAt = now, updatedAt = now, id = id)
            payloads.record(steps.selectById(id).executeAsOne())
        }
    }

    /**
     * After [before] was saved again: automatic copies take the new steps. When the steps did not change,
     * the copies that were up to date stay so, and a later edit of theirs is not mistaken for a pending one.
     */
    fun sourceSaved(before: Routine) {
        val copies = routines.selectLinkedTo(before.id).executeAsList()
        if (copies.isEmpty()) return
        val after = load(before.id) ?: return
        val stepsChanged = after.steps != before.steps || after.variantNames != before.variantNames
        copies.forEach { row ->
            val copy = load(row.id) ?: return@forEach
            val link = copy.link ?: return@forEach
            when {
                stepsChanged && link.mode == LinkMode.AUTO -> save(LinkedSteps.update(after, copy))
                !stepsChanged && link.sourceVersion >= before.version -> advance(copy.id, after.version)
                else -> Unit
            }
        }
    }

    private fun advance(routineId: String, version: Long) {
        routines.moveLink(sourceVersion = version, updatedAt = clock.now().toEpochMilliseconds(), id = routineId)
        payloads.record(routines.selectById(routineId).executeAsOne())
    }

    private fun load(id: String): Routine? {
        val row = routines.selectById(id).executeAsOneOrNull()?.takeIf { it.deleted_at == null } ?: return null
        val dropped =
            steps
                .selectDroppedSources()
                .executeAsList()
                .filter { it.routine_id == id }
                .mapNotNullTo(mutableSetOf()) { it.source_step_id }
        return row.toDomain(steps.selectForRoutine(id).executeAsList(), dropped)
    }
}
