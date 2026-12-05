package it.matteopinna.myroutines.feature.calendar.presentation.planner

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import it.matteopinna.myroutines.core.routine.RoutineVariant
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.calendar.domain.planner.RoutineVariantAdvice
import it.matteopinna.myroutines.feature.calendar.resources.Res
import it.matteopinna.myroutines.feature.calendar.resources.planner_routine_advice
import it.matteopinna.myroutines.feature.calendar.resources.planner_routine_advice_longer
import it.matteopinna.myroutines.feature.calendar.resources.planner_routine_advice_saved
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun RoutinePlannerRow(
    item: PlannerRoutineItem,
    isToday: Boolean,
    onSelectVariant: (RoutineVariant) -> Unit,
    onStart: () -> Unit,
    onResume: () -> Unit,
    onOpenRoutines: () -> Unit,
) {
    val advice = item.advice
    Column(
        Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.small)
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.denseRowGap),
    ) {
        RoutineRowHeader(item, isToday, onStart, onResume, onOpenRoutines)
        RoutineVariantChips(item, onSelectVariant)
        if (advice.differsFromDefault) {
            val reasonsText = advice.reasons.map { stringResource(it.label()) }.joinToString(", ")
            RoutineAdviceRow(
                text = adviceText(advice) + " · " + reasonsText,
                suggested = advice.suggested,
                canUse = item.selectedVariant != advice.suggested,
                onSelectVariant = onSelectVariant,
            )
        }
    }
}

@Composable
private fun adviceText(advice: RoutineVariantAdvice): String {
    val variantName = stringResource(advice.suggested.label())
    val saved = advice.savedMinutes
    return when {
        saved != null && saved > 0 -> {
            stringResource(Res.string.planner_routine_advice_saved, variantName, durationText(saved))
        }

        saved != null && saved < 0 -> {
            stringResource(Res.string.planner_routine_advice_longer, variantName, durationText(-saved))
        }

        else -> {
            stringResource(Res.string.planner_routine_advice, variantName)
        }
    }
}
