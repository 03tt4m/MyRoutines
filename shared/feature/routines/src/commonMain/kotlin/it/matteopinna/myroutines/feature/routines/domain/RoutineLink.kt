package it.matteopinna.myroutines.feature.routines.domain

import it.matteopinna.myroutines.core.routine.RoutineTrigger
import it.matteopinna.myroutines.core.rule.RuleCondition

/** What a linked copy does when its source changes. */
enum class LinkMode {
    ASK,
    AUTO,
    ;

    companion object {
        fun fromStorage(value: String): LinkMode = entries.firstOrNull { it.name == value } ?: ASK
    }
}

/** The tie of a linked copy to the routine it follows (spec §4 Reference/copy, ADR 0022). */
data class RoutineLink(
    val sourceId: String,
    /** Version of the source last taken in, or refused. */
    val sourceVersion: Long,
    val mode: LinkMode = LinkMode.ASK,
    /** Steps of the source dropped from this copy: they do not come back. */
    val dropped: Set<String> = emptySet(),
)

/**
 * Brings a linked copy in line with its source. Only steps travel: those inherited take the content and the
 * order of the source, those added in the copy stay after the step that preceded them, those dropped in the
 * copy stay out and those gone from the source go.
 */
object LinkedSteps {
    fun merge(source: Routine, copy: Routine): List<RoutineStep> {
        val link = copy.link ?: return copy.steps
        val mine = copy.steps.filter { it.sourceStepId != null }.associateBy { it.sourceStepId }
        val result =
            source.steps
                .filterNot { it.id in link.dropped }
                .map { step ->
                    step.copy(
                        id = mine[step.id]?.id ?: (RoutineStep.NEW_ID_PREFIX + step.id),
                        sourceStepId = step.id,
                        condition = step.condition.without(copy.id),
                    )
                }.toMutableList()
        var previous: String? = null
        copy.steps.forEach { step ->
            if (step.sourceStepId == null) {
                val at = previous?.let { id -> result.indexOfFirst { it.id == id } + 1 } ?: 0
                result.add(at, step)
                previous = step.id
            } else if (result.any { it.id == step.id }) {
                previous = step.id
            }
        }
        return result
    }

    /** True when the source moved on since the copy last looked, and updating would change something. */
    fun isPending(source: Routine, copy: Routine): Boolean {
        val link = copy.link ?: return false
        val updated = update(source, copy)
        return source.version > link.sourceVersion &&
            (updated.steps != copy.steps || updated.variantNames != copy.variantNames)
    }

    /** The names of the custom variants travel with the steps that are in them. */
    fun update(source: Routine, copy: Routine): Routine =
        copy.copy(
            steps = merge(source, copy),
            variantNames = copy.variantNames + source.variantNames,
            link = copy.link?.copy(sourceVersion = source.version),
        )

    /** Leaves this version of the source out. */
    fun keep(source: Routine, copy: Routine): Routine =
        copy.copy(link = copy.link?.copy(sourceVersion = source.version))

    /** A copy cannot wait for its own completion, even when its source waits for the copy. */
    private fun RoutineTrigger.without(routineId: String): RoutineTrigger =
        copy(conditions = conditions.filterNot { it is RuleCondition.Completed && it.entityId == routineId })
}
