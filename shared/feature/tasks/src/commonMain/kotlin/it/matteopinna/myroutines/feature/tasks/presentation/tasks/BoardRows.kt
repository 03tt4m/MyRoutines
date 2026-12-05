package it.matteopinna.myroutines.feature.tasks.presentation.tasks

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.tasks.domain.GroupKey
import it.matteopinna.myroutines.feature.tasks.domain.Task
import it.matteopinna.myroutines.feature.tasks.domain.TaskGrouping
import it.matteopinna.myroutines.feature.tasks.domain.TaskLayout
import it.matteopinna.myroutines.feature.tasks.resources.Res
import it.matteopinna.myroutines.feature.tasks.resources.grouping_custom_field_field
import it.matteopinna.myroutines.feature.tasks.resources.grouping_title
import org.jetbrains.compose.resources.stringResource

/** "Raggruppa per" menu and the Elenco/Bacheca/Timeline switch, remembered on this device. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun DisplayRow(
    grouping: TaskGrouping,
    layout: TaskLayout,
    customFieldChoices: List<TaskCustomFieldChoices>,
    customFieldGroupingId: String?,
    onGrouping: (TaskGrouping) -> Unit,
    onCustomFieldGrouping: (String) -> Unit,
    onLayout: (TaskLayout) -> Unit,
) {
    FlowRow(
        modifier = Modifier.padding(top = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item),
        verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.tight),
        itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        var open by remember { mutableStateOf(false) }
        Box {
            TextButton(onClick = { open = true }) {
                val selectedField =
                    customFieldChoices
                        .firstOrNull { it.field.id == customFieldGroupingId }
                        ?.takeIf { grouping == TaskGrouping.CUSTOM_FIELD }
                val groupingName =
                    selectedField?.let { stringResource(Res.string.grouping_custom_field_field, it.field.name) }
                        ?: stringResource(grouping.label())
                Text("${stringResource(Res.string.grouping_title)}: $groupingName")
                Icon(Icons.Rounded.ArrowDropDown, contentDescription = null)
            }
            DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
                TaskGrouping.entries.filterNot { it == TaskGrouping.CUSTOM_FIELD }.forEach { option ->
                    DropdownMenuItem(
                        text = { Text(stringResource(option.label())) },
                        onClick = {
                            open = false
                            onGrouping(option)
                        },
                    )
                }
                customFieldChoices.forEach { choices ->
                    DropdownMenuItem(
                        text = {
                            Text(stringResource(Res.string.grouping_custom_field_field, choices.field.name))
                        },
                        onClick = {
                            open = false
                            onCustomFieldGrouping(choices.field.id)
                        },
                    )
                }
            }
        }
        val layouts = TaskLayout.entries
        SingleChoiceSegmentedButtonRow {
            layouts.forEachIndexed { index, option ->
                SegmentedButton(
                    selected = option == layout,
                    onClick = { onLayout(option) },
                    shape = SegmentedButtonDefaults.itemShape(index, layouts.size),
                    icon = {},
                    label = { Text(stringResource(option.label()), maxLines = 1) },
                )
            }
        }
    }
}

/** Callbacks of a card on the board, the same as a row of the list plus the move. */
internal class BoardActions(
    val onToggle: (Task) -> Unit,
    val onOpen: (Task) -> Unit,
    val onPick: (Task) -> Unit,
    val onDelete: (Task) -> Unit,
    val onMove: (Task, GroupKey) -> Unit,
)
