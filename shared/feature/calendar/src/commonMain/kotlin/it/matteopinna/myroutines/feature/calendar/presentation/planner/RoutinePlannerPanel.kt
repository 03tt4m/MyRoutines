package it.matteopinna.myroutines.feature.calendar.presentation.planner

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import it.matteopinna.myroutines.core.routine.RoutineVariant
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.calendar.domain.planner.RoutineVariantAdvice
import it.matteopinna.myroutines.feature.calendar.domain.planner.RoutineVariantReason
import it.matteopinna.myroutines.feature.calendar.resources.Res
import it.matteopinna.myroutines.feature.calendar.resources.planner_routine_advice
import it.matteopinna.myroutines.feature.calendar.resources.planner_routine_advice_longer
import it.matteopinna.myroutines.feature.calendar.resources.planner_routine_advice_saved
import it.matteopinna.myroutines.feature.calendar.resources.planner_routine_done
import it.matteopinna.myroutines.feature.calendar.resources.planner_routine_resume
import it.matteopinna.myroutines.feature.calendar.resources.planner_routine_running
import it.matteopinna.myroutines.feature.calendar.resources.planner_routine_start
import it.matteopinna.myroutines.feature.calendar.resources.planner_routine_use
import it.matteopinna.myroutines.feature.calendar.resources.planner_routines_hide
import it.matteopinna.myroutines.feature.calendar.resources.planner_routines_show
import it.matteopinna.myroutines.feature.calendar.resources.planner_routines_tip
import it.matteopinna.myroutines.feature.calendar.resources.planner_routines_title
import it.matteopinna.myroutines.feature.calendar.resources.variant_full
import it.matteopinna.myroutines.feature.calendar.resources.variant_reason_free
import it.matteopinna.myroutines.feature.calendar.resources.variant_reason_high_energy
import it.matteopinna.myroutines.feature.calendar.resources.variant_reason_low_energy
import it.matteopinna.myroutines.feature.calendar.resources.variant_reason_low_free_time
import it.matteopinna.myroutines.feature.calendar.resources.variant_reason_low_time
import it.matteopinna.myroutines.feature.calendar.resources.variant_reason_overload
import it.matteopinna.myroutines.feature.calendar.resources.variant_reason_recovery
import it.matteopinna.myroutines.feature.calendar.resources.variant_reason_study
import it.matteopinna.myroutines.feature.calendar.resources.variant_reason_travel
import it.matteopinna.myroutines.feature.calendar.resources.variant_reason_workout
import it.matteopinna.myroutines.feature.calendar.resources.variant_short
import it.matteopinna.myroutines.feature.calendar.resources.variant_standard
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/**
 * Shows routine variant suggestions and per-day variant selectors inside the Planner summary.
 * The routine template itself is never overwritten: choices apply to the selected day only.
 */
@Composable
internal fun RoutinePlannerPanel(
    routines: List<PlannerRoutineItem>,
    isToday: Boolean,
    onSelectVariant: (String, RoutineVariant) -> Unit,
    onStartRoutine: (String, RoutineVariant) -> Unit,
    onResumeRun: (String) -> Unit,
    onOpenRoutines: () -> Unit,
) {
    if (routines.isEmpty()) return
    var expanded by rememberSaveable { mutableStateOf(false) }
    val pendingSuggestions =
        routines.filter { it.advice.differsFromDefault && it.selectedVariant != it.advice.suggested }

    if (!expanded) {
        pendingSuggestions.forEach { item ->
            val advice = item.advice
            val variantName = stringResource(advice.suggested.label())
            val reasonText = advice.reasons.map { stringResource(it.label()) }.joinToString(", ")
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item),
            ) {
                Icon(Icons.Rounded.Info, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text(
                    stringResource(Res.string.planner_routines_tip, advice.routine.title, variantName, reasonText),
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.weight(1f),
                )
                OutlinedButton(
                    onClick = { onSelectVariant(advice.routine.routineId, advice.suggested) },
                ) {
                    Text(stringResource(Res.string.planner_routine_use, variantName))
                }
            }
        }
    }

    Row(
        Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.small)
            .clickable { expanded = !expanded }
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            stringResource(Res.string.planner_routines_title, routines.size),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
        Text(
            stringResource(if (expanded) Res.string.planner_routines_hide else Res.string.planner_routines_show),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary,
        )
        Icon(
            if (expanded) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
        )
    }

    if (expanded) {
        Column(verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
            routines.forEach { item ->
                RoutinePlannerRow(
                    item = item,
                    isToday = isToday,
                    onSelectVariant = { onSelectVariant(item.advice.routine.routineId, it) },
                    onStart = { onStartRoutine(item.advice.routine.routineId, item.selectedVariant) },
                    onResume = {
                        item.advice.routine.activeRunId
                            ?.let(onResumeRun)
                    },
                    onOpenRoutines = onOpenRoutines,
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RoutinePlannerRow(
    item: PlannerRoutineItem,
    isToday: Boolean,
    onSelectVariant: (RoutineVariant) -> Unit,
    onStart: () -> Unit,
    onResume: () -> Unit,
    onOpenRoutines: () -> Unit,
) {
    val advice = item.advice
    val routine = advice.routine
    Column(
        Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.small)
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.denseRowGap),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item),
        ) {
            Column(Modifier.weight(1f).clickable(onClick = onOpenRoutines)) {
                Text(
                    routine.title,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                val statusText =
                    when {
                        routine.activeRunId != null -> {
                            val activeLabel = stringResource((routine.activeVariant ?: routine.defaultVariant).label())
                            stringResource(Res.string.planner_routine_running, activeLabel)
                        }

                        routine.doneOnDay -> {
                            stringResource(Res.string.planner_routine_done)
                        }

                        else -> {
                            item.effectiveMinutes?.let(::durationText)
                        }
                    }
                if (statusText != null) {
                    Text(
                        statusText,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            when {
                routine.doneOnDay -> {
                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = AppTheme.semanticColors.positive)
                }

                isToday && routine.activeRunId != null -> {
                    OutlinedButton(onClick = onResume) {
                        Text(stringResource(Res.string.planner_routine_resume))
                    }
                }

                isToday -> {
                    val selectedLabel = stringResource(item.selectedVariant.label())
                    OutlinedButton(onClick = onStart) {
                        Text(stringResource(Res.string.planner_routine_start, selectedLabel))
                    }
                }
            }
        }

        if (!routine.doneOnDay && routine.activeRunId == null && routine.availableVariants.size > 1) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item),
                verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.tight),
            ) {
                RoutineVariant.entries
                    .filter { it in routine.availableVariants }
                    .forEach { variant ->
                        val minutes = routine.minutesFor(variant)
                        val name = stringResource(variant.label())
                        val chipLabel = if (minutes != null) "$name · ${durationText(minutes)}" else name
                        FilterChip(
                            selected = variant == item.selectedVariant,
                            onClick = { onSelectVariant(variant) },
                            label = { Text(chipLabel) },
                        )
                    }
            }
        }

        if (advice.differsFromDefault) {
            val reasonsText = advice.reasons.map { stringResource(it.label()) }.joinToString(", ")
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item),
            ) {
                Text(
                    adviceText(advice) + " · " + reasonsText,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f),
                )
                if (item.selectedVariant != advice.suggested) {
                    TextButton(onClick = { onSelectVariant(advice.suggested) }) {
                        Text(stringResource(Res.string.planner_routine_use, stringResource(advice.suggested.label())))
                    }
                }
            }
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

internal fun RoutineVariant.label(): StringResource =
    when (this) {
        RoutineVariant.SHORT -> Res.string.variant_short
        RoutineVariant.STANDARD -> Res.string.variant_standard
        RoutineVariant.FULL -> Res.string.variant_full
    }

internal fun RoutineVariantReason.label(): StringResource =
    when (this) {
        RoutineVariantReason.OVERLOAD -> Res.string.variant_reason_overload
        RoutineVariantReason.LOW_ENERGY -> Res.string.variant_reason_low_energy
        RoutineVariantReason.HIGH_ENERGY -> Res.string.variant_reason_high_energy
        RoutineVariantReason.PROFILE_RECOVERY -> Res.string.variant_reason_recovery
        RoutineVariantReason.PROFILE_LOW_TIME -> Res.string.variant_reason_low_time
        RoutineVariantReason.PROFILE_FREE -> Res.string.variant_reason_free
        RoutineVariantReason.PROFILE_TRAVEL -> Res.string.variant_reason_travel
        RoutineVariantReason.PROFILE_STUDY -> Res.string.variant_reason_study
        RoutineVariantReason.PROFILE_WORKOUT -> Res.string.variant_reason_workout
        RoutineVariantReason.LOW_FREE_TIME -> Res.string.variant_reason_low_free_time
    }
