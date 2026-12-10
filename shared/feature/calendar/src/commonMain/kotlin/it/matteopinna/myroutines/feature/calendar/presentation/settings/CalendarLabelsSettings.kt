package it.matteopinna.myroutines.feature.calendar.presentation.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import it.matteopinna.myroutines.core.calendar.CalendarLabel
import it.matteopinna.myroutines.core.calendar.CalendarLabelPalette
import it.matteopinna.myroutines.designsystem.component.OutlinedButton
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.calendar.resources.Res
import it.matteopinna.myroutines.feature.calendar.resources.calendar_label_color
import it.matteopinna.myroutines.feature.calendar.resources.calendar_label_name
import it.matteopinna.myroutines.feature.calendar.resources.calendar_labels_add
import it.matteopinna.myroutines.feature.calendar.resources.calendar_labels_delete
import it.matteopinna.myroutines.feature.calendar.resources.calendar_labels_description
import it.matteopinna.myroutines.feature.calendar.resources.calendar_labels_failed
import it.matteopinna.myroutines.feature.calendar.resources.calendar_labels_none
import it.matteopinna.myroutines.feature.calendar.resources.calendar_labels_save
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

/** For each of the user's calendars, a table of labels: colour and name, as Google keeps them. */
@Composable
internal fun CalendarLabelsSection() {
    val viewModel = koinViewModel<CalendarLabelsViewModel>()
    val calendars by viewModel.calendars.collectAsStateWithLifecycle()
    Column(verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
        Text(
            stringResource(Res.string.calendar_labels_description),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (calendars.isEmpty()) Text(stringResource(Res.string.calendar_labels_none))
        calendars.forEach { CalendarTable(it, viewModel) }
    }
}

@Composable
private fun CalendarTable(calendar: CalendarLabelsRow, viewModel: CalendarLabelsViewModel) {
    Text(calendar.title, style = MaterialTheme.typography.titleMedium)
    calendar.labels.forEachIndexed { index, label ->
        LabelRow(
            label = label,
            onChange = { viewModel.change(calendar.calendarId, index, it) },
            onDelete = { viewModel.remove(calendar.calendarId, index) },
        )
    }
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        OutlinedButton(onClick = { viewModel.add(calendar.calendarId) }) {
            Text(stringResource(Res.string.calendar_labels_add))
        }
        if (calendar.changed) {
            OutlinedButton(onClick = { viewModel.save(calendar.calendarId) }) {
                Text(stringResource(Res.string.calendar_labels_save))
            }
        }
    }
    if (calendar.failed) {
        Text(stringResource(Res.string.calendar_labels_failed), color = MaterialTheme.colorScheme.error)
    }
}

@Composable
private fun LabelRow(label: CalendarLabel, onChange: (CalendarLabel) -> Unit, onDelete: () -> Unit) {
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ColorChoice(label.color) { onChange(label.copy(color = it)) }
        OutlinedTextField(
            value = label.name,
            onValueChange = { onChange(label.copy(name = it.take(CalendarLabel.MAX_NAME))) },
            label = { Text(stringResource(Res.string.calendar_label_name)) },
            singleLine = true,
            modifier = Modifier.weight(1f),
        )
        IconButton(onClick = onDelete) {
            Icon(Icons.Rounded.Delete, stringResource(Res.string.calendar_labels_delete))
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ColorChoice(color: Int, onSelect: (Int) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        Dot(color) { open = true }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            FlowRow(Modifier.width(264.dp).padding(8.dp), maxItemsInEachRow = 6) {
                CalendarLabelPalette.colors.forEach { option ->
                    Dot(option) {
                        open = false
                        onSelect(option)
                    }
                }
            }
        }
    }
}

@Composable
private fun Dot(color: Int, onClick: () -> Unit) {
    val description = stringResource(Res.string.calendar_label_color)
    Box(
        Modifier
            .size(
                40.dp,
            ).clip(CircleShape)
            .clickable(onClickLabel = description, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Box(Modifier.size(28.dp).clip(CircleShape).background(Color(color)))
    }
}
