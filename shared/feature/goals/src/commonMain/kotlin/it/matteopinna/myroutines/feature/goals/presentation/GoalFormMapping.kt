package it.matteopinna.myroutines.feature.goals.presentation

import it.matteopinna.myroutines.feature.goals.domain.Goal
import it.matteopinna.myroutines.feature.goals.domain.GoalKind

internal fun Goal.toForm(): GoalForm {
    fun text(value: Double?): String =
        value
            ?.let {
                formatNumber(
                    if (kind ==
                        GoalKind.TIME
                    ) {
                        it / DECIMAL_MINUTES_PER_HOUR
                    } else {
                        it
                    },
                    decimals = 2,
                )
            }.orEmpty()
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
    )
}
