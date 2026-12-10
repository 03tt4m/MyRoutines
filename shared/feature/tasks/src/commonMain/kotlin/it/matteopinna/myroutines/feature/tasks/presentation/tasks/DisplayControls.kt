package it.matteopinna.myroutines.feature.tasks.presentation.tasks

import androidx.compose.foundation.layout.Box
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import it.matteopinna.myroutines.designsystem.component.SegmentedPills
import it.matteopinna.myroutines.designsystem.component.TextButton
import it.matteopinna.myroutines.feature.tasks.domain.TaskGrouping
import it.matteopinna.myroutines.feature.tasks.domain.TaskLayout
import it.matteopinna.myroutines.feature.tasks.resources.Res
import it.matteopinna.myroutines.feature.tasks.resources.grouping_custom_field_field
import it.matteopinna.myroutines.feature.tasks.resources.grouping_title
import org.jetbrains.compose.resources.stringResource

/** Elenco, Bacheca or Timeline. */
@Composable
internal fun LayoutPills(layout: TaskLayout, onLayout: (TaskLayout) -> Unit) {
    val layouts = TaskLayout.entries
    SegmentedPills(
        options = layouts.map { stringResource(it.label()) },
        selected = layouts.indexOf(layout),
        onSelected = { onLayout(layouts[it]) },
    )
}

@Composable
internal fun GroupingMenu(
    grouping: TaskGrouping,
    customFieldChoices: List<TaskCustomFieldChoices>,
    customFieldGroupingId: String?,
    onGrouping: (TaskGrouping) -> Unit,
    onCustomFieldGrouping: (String) -> Unit,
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
                    text = { Text(stringResource(Res.string.grouping_custom_field_field, choices.field.name)) },
                    onClick = {
                        open = false
                        onCustomFieldGrouping(choices.field.id)
                    },
                )
            }
        }
    }
}
