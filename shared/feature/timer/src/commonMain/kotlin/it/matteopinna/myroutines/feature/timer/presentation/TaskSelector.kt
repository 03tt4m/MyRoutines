package it.matteopinna.myroutines.feature.timer.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import it.matteopinna.myroutines.designsystem.component.FilterChip
import it.matteopinna.myroutines.designsystem.component.OutlinedButton
import it.matteopinna.myroutines.designsystem.component.TextButton
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.timer.domain.InterruptionCategory
import it.matteopinna.myroutines.feature.timer.domain.TaskOption
import it.matteopinna.myroutines.feature.timer.domain.TimerPreset
import it.matteopinna.myroutines.feature.timer.domain.displayName
import it.matteopinna.myroutines.feature.timer.resources.Res
import it.matteopinna.myroutines.feature.timer.resources.interruption_notifications
import it.matteopinna.myroutines.feature.timer.resources.interruption_other
import it.matteopinna.myroutines.feature.timer.resources.interruption_people
import it.matteopinna.myroutines.feature.timer.resources.interruption_personal
import it.matteopinna.myroutines.feature.timer.resources.interruption_phone
import it.matteopinna.myroutines.feature.timer.resources.interruption_question
import it.matteopinna.myroutines.feature.timer.resources.link_task
import it.matteopinna.myroutines.feature.timer.resources.no_task
import it.matteopinna.myroutines.feature.timer.resources.preset_edit
import it.matteopinna.myroutines.feature.timer.resources.preset_new
import it.matteopinna.myroutines.feature.timer.resources.start
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun TaskSelector(
    selected: TaskOption?,
    tasks: List<TaskOption>,
    onSelected: (TaskOption?) -> Unit,
    selectedFallback: String? = null,
) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        OutlinedButton(onClick = { expanded = true }, modifier = Modifier.fillMaxWidth()) {
            Text(
                selected?.title ?: selectedFallback ?: stringResource(Res.string.link_task),
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Icon(Icons.Rounded.ArrowDropDown, contentDescription = null)
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            DropdownMenuItem(
                text = { Text(stringResource(Res.string.no_task)) },
                onClick = {
                    expanded = false
                    onSelected(null)
                },
            )
            tasks.forEach { task ->
                DropdownMenuItem(
                    text = {
                        Text(
                            task.title,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(start = if (task.isSubtask) 16.dp else 0.dp),
                        )
                    },
                    onClick = {
                        expanded = false
                        onSelected(task)
                    },
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun PresetPicker(
    presets: List<TimerPreset>,
    selected: TimerPreset?,
    onSelected: (TimerPreset) -> Unit,
    onEdit: (TimerPreset?) -> Unit,
) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item),
        verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.tight),
    ) {
        presets.forEach { preset ->
            FilterChip(
                shape = MaterialTheme.shapes.small,
                selected = preset.id == selected?.id,
                onClick = { onSelected(preset) },
                label = { Text(preset.displayName) },
            )
        }
        if (selected != null) {
            TextButton(onClick = { onEdit(selected) }) { Text(stringResource(Res.string.preset_edit)) }
        }
        TextButton(onClick = { onEdit(null) }) {
            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(ButtonDefaults.IconSize))
            Text(stringResource(Res.string.preset_new), modifier = Modifier.padding(start = ButtonDefaults.IconSpacing))
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun InterruptionPicker(selected: InterruptionCategory?, onSelected: (InterruptionCategory) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.tight)) {
        Text(
            stringResource(Res.string.interruption_question),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
            InterruptionCategory.entries.forEach { category ->
                FilterChip(
                    shape = MaterialTheme.shapes.small,
                    selected = category == selected,
                    onClick = { onSelected(category) },
                    label = { Text(stringResource(category.label())) },
                )
            }
        }
    }
}

internal fun InterruptionCategory.label(): StringResource =
    when (this) {
        InterruptionCategory.PEOPLE -> Res.string.interruption_people
        InterruptionCategory.PHONE -> Res.string.interruption_phone
        InterruptionCategory.NOTIFICATIONS -> Res.string.interruption_notifications
        InterruptionCategory.PERSONAL -> Res.string.interruption_personal
        InterruptionCategory.OTHER -> Res.string.interruption_other
    }
