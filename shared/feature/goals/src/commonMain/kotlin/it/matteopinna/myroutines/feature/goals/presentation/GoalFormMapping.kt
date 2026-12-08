package it.matteopinna.myroutines.feature.goals.presentation

import it.matteopinna.myroutines.core.error.AppError
import it.matteopinna.myroutines.feature.goals.domain.Goal
import it.matteopinna.myroutines.feature.goals.domain.GoalKind
import it.matteopinna.myroutines.feature.goals.resources.Res
import it.matteopinna.myroutines.feature.goals.resources.editor_error_dates
import it.matteopinna.myroutines.feature.goals.resources.editor_error_levels
import it.matteopinna.myroutines.feature.goals.resources.editor_error_parent
import it.matteopinna.myroutines.feature.goals.resources.editor_error_percent
import it.matteopinna.myroutines.feature.goals.resources.editor_error_rules
import it.matteopinna.myroutines.feature.goals.resources.editor_error_start
import it.matteopinna.myroutines.feature.goals.resources.editor_error_target
import it.matteopinna.myroutines.feature.goals.resources.editor_error_title
import org.jetbrains.compose.resources.StringResource

internal fun Goal.toForm(): GoalForm {
    fun text(value: Double?): String =
        value?.let { if (kind == GoalKind.TIME) formatClock(it) else formatNumber(it, decimals = 2) }.orEmpty()
    return GoalForm(
        title = title,
        kind = kind,
        period = period,
        startDate = startDate,
        dueDate = dueDate,
        unit = unit,
        minimum = text(levels.minimum),
        target = text(levels.target),
        ideal = text(levels.ideal),
        bonus = text(levels.bonus),
        maximum = text(levels.maximum),
        color = color,
        notes = notes,
        startValue = startValue?.let { formatNumber(it, decimals = 2) }.orEmpty(),
        parentId = parentId,
        rules = rules ?: defaultRules,
    )
}

/** What to tell the user about a goal that cannot be saved; null when it is not about a field. */
internal fun editorMessage(error: AppError, kind: GoalKind?): StringResource? =
    when {
        error !is AppError.Validation -> null
        error.field == "title" -> Res.string.editor_error_title
        error.field == "rules" -> Res.string.editor_error_rules
        error.field == "dueDate" -> Res.string.editor_error_dates
        error.field == "startValue" -> Res.string.editor_error_start
        error.field == "parentId" -> Res.string.editor_error_parent
        error.field == "target" && kind == GoalKind.COMPLETION -> Res.string.editor_error_percent
        error.field == "target" -> Res.string.editor_error_target
        else -> Res.string.editor_error_levels
    }
