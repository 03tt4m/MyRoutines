package it.matteopinna.myroutines.feature.routines.domain

/** One place in a reshaped run: a step it already has, possibly refreshed, or a step from the template. */
sealed interface RunSlot {
    data class Kept(
        val step: RunStep,
        /** The template step to copy title, requirement and minutes from, when they changed. */
        val refresh: RoutineStep? = null,
    ) : RunSlot

    data class Added(
        val step: RoutineStep,
    ) : RunSlot
}

data class RunReshape(
    val slots: List<RunSlot>,
    val removed: List<RunStep>,
) {
    /** True when applying it would change nothing. */
    fun isNoOp(current: List<RunStep>): Boolean =
        removed.isEmpty() &&
            slots.all { it is RunSlot.Kept && it.refresh == null } &&
            slots.map { (it as RunSlot.Kept).step.id } == current.map { it.id }
}

/**
 * Brings the unfinished part of a run in line with a list of template steps (spec §4 Reference/copy:
 * "safely update selected unfinished parts", Variants: "change variant during execution").
 *
 * History is never rewritten: steps done or skipped stay as they are, and so do the steps added during
 * the run. A pending step from the template stays if [target] still has it (refreshed when [refresh] is
 * set) and goes otherwise. A phase goes only when no done or skipped step sits under it. Template steps
 * the run lacks come in after the closest earlier template step the run has.
 */
object RunReshaper {
    fun reshape(
        current: List<RunStep>,
        target: List<RoutineStep>,
        refresh: Boolean,
    ): RunReshape {
        val wanted = target.associateBy { it.id }
        val removed = mutableListOf<RunStep>()
        val slots = mutableListOf<RunSlot>()
        current.forEachIndexed { index, step ->
            val template = step.stepId?.let(wanted::get)
            val keep =
                when {
                    step.stepId == null -> {
                        true
                    }

                    template != null -> {
                        true
                    }

                    step.isPhase -> {
                        current.drop(index + 1).takeWhile { !it.isPhase }.any {
                            it.state !=
                                StepState.PENDING
                        }
                    }

                    else -> {
                        step.state != StepState.PENDING
                    }
                }
            if (!keep) {
                removed += step
                return@forEachIndexed
            }
            val update = template?.takeIf { refresh && step.state == StepState.PENDING && it.differsFrom(step) }
            slots += RunSlot.Kept(step, update)
        }
        target.forEachIndexed { index, step ->
            if (slots.any { it.templateId == step.id }) return@forEachIndexed
            val previous =
                target.take(index).reversed().firstNotNullOfOrNull { earlier ->
                    slots
                        .indexOfFirst {
                            it.templateId ==
                                earlier.id
                        }.takeIf { it >= 0 }
                }
            val at =
                when {
                    previous != null -> previous + 1
                    slots.any { it.templateId != null } -> slots.indexOfFirst { it.templateId != null }
                    else -> slots.size
                }
            slots.add(at, RunSlot.Added(step))
        }
        return RunReshape(slots, removed)
    }

    private val RunSlot.templateId: String?
        get() =
            when (this) {
                is RunSlot.Kept -> step.stepId
                is RunSlot.Added -> step.id
            }

    private fun RoutineStep.differsFrom(step: RunStep): Boolean =
        title != step.title || requirement != step.requirement || minutes != step.minutes
}

/**
 * The template that "Salva nel modello" writes from a run (spec §4 Execution: saving to the template
 * is an explicit choice). Steps of other variants keep their places; the run's steps take the run's
 * order and content; steps removed from the run leave the template; steps added during the run join
 * it in every variant, right after the run step before them.
 */
object TemplateFromRun {
    fun merge(
        template: List<RoutineStep>,
        run: RoutineRun,
        newId: () -> String,
    ): Pair<List<RoutineStep>, Map<String, String>> {
        val dropped = run.removed.mapNotNullTo(mutableSetOf()) { it.stepId }
        val byId = template.associateBy { it.id }
        val inRun = run.steps.filter { it.stepId != null && it.stepId in byId }
        val inRunIds = inRun.mapNotNullTo(mutableSetOf()) { it.stepId }
        // Slots the run's template steps occupy, filled in the run's order.
        val queue = ArrayDeque(inRun)
        val result =
            template
                .filter { it.id !in dropped }
                .map { step ->
                    if (step.id in inRunIds) {
                        val runStep = queue.removeFirst()
                        val stepId = requireNotNull(runStep.stepId) { "passo senza stepId" }
                        byId.getValue(stepId).copy(
                            title = runStep.title,
                            requirement = runStep.requirement,
                            minutes = runStep.minutes,
                        )
                    } else {
                        step
                    }
                }.toMutableList()
        val links = mutableMapOf<String, String>()
        var anchor: String? = null
        run.steps.forEach { runStep ->
            val linked = runStep.stepId?.takeIf { it in byId }
            if (linked != null) {
                anchor = linked
                return@forEach
            }
            val id = newId()
            val added =
                RoutineStep(id, runStep.title, runStep.isPhase, runStep.requirement, runStep.minutes, Variant.ALL)
            val at = anchor?.let { a -> result.indexOfFirst { it.id == a } + 1 } ?: 0
            result.add(at, added)
            links[runStep.id] = id
            anchor = id
        }
        return result to links
    }
}
