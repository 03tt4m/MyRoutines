package it.matteopinna.myroutines.feature.routines.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import it.matteopinna.myroutines.designsystem.component.FilterChip
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.routines.domain.Requirement
import it.matteopinna.myroutines.feature.routines.domain.Routine
import it.matteopinna.myroutines.feature.routines.domain.RoutineStep
import it.matteopinna.myroutines.feature.routines.resources.Res
import it.matteopinna.myroutines.feature.routines.resources.delete
import it.matteopinna.myroutines.feature.routines.resources.move_down
import it.matteopinna.myroutines.feature.routines.resources.move_up
import it.matteopinna.myroutines.feature.routines.resources.phase
import it.matteopinna.myroutines.feature.routines.resources.step_condition_none
import it.matteopinna.myroutines.feature.routines.resources.step_condition_title
import org.jetbrains.compose.resources.stringResource

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun StepEditor(
    step: RoutineStep,
    routine: Routine,
    others: List<Routine>,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    onChange: (RoutineStep) -> Unit,
    onMove: (Int) -> Unit,
    onRemove: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Column(
        Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .background(if (step.isPhase) colors.secondaryContainer else colors.surfaceContainer)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.tight),
    ) {
        val phaseLabel: (@Composable () -> Unit)? =
            if (step.isPhase) {
                { Text(stringResource(Res.string.phase)) }
            } else {
                null
            }
        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = step.title,
                onValueChange = { onChange(step.copy(title = it)) },
                label = phaseLabel,
                textStyle =
                    if (step.isPhase) {
                        MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold)
                    } else {
                        MaterialTheme.typography.bodyLarge
                    },
                singleLine = true,
                modifier = Modifier.weight(1f),
            )
            IconButton(onClick = { onMove(-1) }, enabled = canMoveUp) {
                Icon(Icons.Rounded.KeyboardArrowUp, contentDescription = stringResource(Res.string.move_up))
            }
            IconButton(onClick = { onMove(1) }, enabled = canMoveDown) {
                Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = stringResource(Res.string.move_down))
            }
            IconButton(onClick = onRemove) {
                Icon(Icons.Rounded.Close, contentDescription = stringResource(Res.string.delete))
            }
        }
        if (!step.isPhase) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item),
                verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.tight),
                itemVerticalAlignment = Alignment.CenterVertically,
            ) {
                RequirementChips(step.requirement) { onChange(step.copy(requirement = it)) }
                MinutesStepper(step.minutes) { onChange(step.copy(minutes = it)) }
                routine.variants.forEach { variant ->
                    FilterChip(
                        shape = MaterialTheme.shapes.small,
                        selected = variant in step.variants,
                        onClick = {
                            val variants =
                                if (variant in
                                    step.variants
                                ) {
                                    step.variants - variant
                                } else {
                                    step.variants + variant
                                }
                            onChange(step.copy(variants = variants))
                        },
                        label = { Text(variantName(variant, routine)) },
                    )
                }
            }
            if (step.requirement == Requirement.CONDITIONAL) {
                TriggerSection(
                    trigger = step.condition,
                    others = others,
                    onChange = { onChange(step.copy(condition = it)) },
                    title = Res.string.step_condition_title,
                    emptyText = Res.string.step_condition_none,
                )
            }
        }
    }
}
