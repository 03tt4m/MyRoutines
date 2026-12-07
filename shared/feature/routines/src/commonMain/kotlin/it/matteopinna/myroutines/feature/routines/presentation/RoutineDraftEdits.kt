package it.matteopinna.myroutines.feature.routines.presentation

import it.matteopinna.myroutines.core.error.AppError
import it.matteopinna.myroutines.feature.routines.domain.Routine
import it.matteopinna.myroutines.feature.routines.domain.RoutineStep
import it.matteopinna.myroutines.feature.routines.resources.Res
import it.matteopinna.myroutines.feature.routines.resources.error_condition
import it.matteopinna.myroutines.feature.routines.resources.error_interval
import it.matteopinna.myroutines.feature.routines.resources.error_quantity
import it.matteopinna.myroutines.feature.routines.resources.error_step_title
import it.matteopinna.myroutines.feature.routines.resources.error_step_variants
import it.matteopinna.myroutines.feature.routines.resources.error_streak
import it.matteopinna.myroutines.feature.routines.resources.error_target
import it.matteopinna.myroutines.feature.routines.resources.error_title
import it.matteopinna.myroutines.feature.routines.resources.error_variant_name
import org.jetbrains.compose.resources.StringResource

// Changes to the draft of the routine editor that do not need the repository.

internal fun Routine.withStep(step: RoutineStep): Routine =
    copy(
        steps =
            steps.map {
                if (it.id ==
                    step.id
                ) {
                    step
                } else {
                    it
                }
            },
    )

internal fun Routine.withStepMoved(step: RoutineStep, offset: Int): Routine {
    val index = steps.indexOfFirst { it.id == step.id }
    val target = index + offset
    if (index < 0 || target !in steps.indices) return this
    return copy(steps = steps.toMutableList().apply { add(target, removeAt(index)) })
}

/** In a linked copy, a step dropped here stays out when the copy follows its source again. */
internal fun Routine.withoutStep(step: RoutineStep): Routine {
    val dropped = step.sourceStepId
    return copy(
        steps = steps.filterNot { it.id == step.id },
        link = if (dropped == null) link else link?.copy(dropped = link.dropped + dropped),
    )
}

/** The message for a routine that cannot be saved; null when the error is not about its content. */
internal fun AppError.routineMessage(): StringResource? {
    if (this !is AppError.Validation) return null
    return when (field) {
        "title" -> Res.string.error_title
        "variants" -> Res.string.error_step_variants
        "variantName" -> Res.string.error_variant_name
        "quantity" -> Res.string.error_quantity
        "interval" -> Res.string.error_interval
        "target" -> Res.string.error_target
        "streak" -> Res.string.error_streak
        "condition", "trigger" -> Res.string.error_condition
        else -> Res.string.error_step_title
    }
}
