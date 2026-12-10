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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import it.matteopinna.myroutines.core.calendar.CalendarLabel
import it.matteopinna.myroutines.designsystem.component.OutlinedButton
import it.matteopinna.myroutines.designsystem.component.TextButton
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.calendar.resources.Res
import it.matteopinna.myroutines.feature.calendar.resources.calendar_colors_calendar
import it.matteopinna.myroutines.feature.calendar.resources.calendar_colors_named
import it.matteopinna.myroutines.feature.calendar.resources.calendar_colors_no_match
import it.matteopinna.myroutines.feature.calendar.resources.calendar_colors_others
import it.matteopinna.myroutines.feature.calendar.resources.calendar_colors_others_hint
import it.matteopinna.myroutines.feature.calendar.resources.calendar_colors_retry
import it.matteopinna.myroutines.feature.calendar.resources.calendar_colors_search
import it.matteopinna.myroutines.feature.calendar.resources.calendar_labels_add
import it.matteopinna.myroutines.feature.calendar.resources.calendar_labels_description
import it.matteopinna.myroutines.feature.calendar.resources.calendar_labels_failed
import it.matteopinna.myroutines.feature.calendar.resources.calendar_labels_none
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

/** Beyond this many named labels a search field helps. */
private const val SEARCH_FROM = 8

/** The label being edited: [index] is null for a new one. */
private data class Editing(
    val index: Int?,
    val label: CalendarLabel,
)

/** One calendar at a time: its named labels on top, the other colours below. Saved to Google at once. */
@Composable
internal fun CalendarColorsSection() {
    val viewModel = koinViewModel<CalendarLabelsViewModel>()
    val calendars by viewModel.calendars.collectAsStateWithLifecycle()
    var selected by rememberSaveable { mutableStateOf<String?>(null) }
    val calendar = calendars.firstOrNull { it.calendarId == selected } ?: calendars.firstOrNull()
    Column(verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
        Text(
            stringResource(Res.string.calendar_labels_description),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (calendar == null) {
            Text(stringResource(Res.string.calendar_labels_none))
        } else {
            CalendarSelector(calendars, calendar) { selected = it }
            CalendarColors(calendar, viewModel)
        }
    }
}

@Composable
private fun CalendarSelector(
    calendars: List<CalendarLabelsRow>,
    current: CalendarLabelsRow,
    onSelect: (String) -> Unit,
) {
    var open by remember { mutableStateOf(false) }
    Box {
        OutlinedButton(onClick = { open = true }) {
            Text(stringResource(Res.string.calendar_colors_calendar, current.title))
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            calendars.forEach {
                DropdownMenuItem(
                    text = { Text(it.title) },
                    onClick = {
                        open = false
                        onSelect(it.calendarId)
                    },
                )
            }
        }
    }
}

@Composable
private fun CalendarColors(calendar: CalendarLabelsRow, viewModel: CalendarLabelsViewModel) {
    var query by remember(calendar.calendarId) { mutableStateOf("") }
    var editing by remember(calendar.calendarId) { mutableStateOf<Editing?>(null) }
    val named = namedLabels(calendar.labels, query)
    if (namedLabels(calendar.labels).size > SEARCH_FROM) {
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            label = { Text(stringResource(Res.string.calendar_colors_search)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
    }
    if (query.isNotBlank() && named.isEmpty()) Text(stringResource(Res.string.calendar_colors_no_match))
    if (named.isNotEmpty()) {
        Text(stringResource(Res.string.calendar_colors_named), style = MaterialTheme.typography.titleSmall)
    }
    named.forEach { (index, label) -> NamedRow(label) { editing = Editing(index, label) } }
    OtherColors(calendar.labels) { editing = it }
    if (calendar.failed) {
        Text(stringResource(Res.string.calendar_labels_failed), color = MaterialTheme.colorScheme.error)
        TextButton(onClick = { viewModel.save(calendar.calendarId) }) {
            Text(stringResource(Res.string.calendar_colors_retry))
        }
    }
    editing?.let { edit ->
        val index = edit.index
        LabelEditDialog(
            label = edit.label,
            onDismiss = { editing = null },
            onSave = {
                editing = null
                viewModel.put(calendar.calendarId, index, it)
            },
            onDelete =
                index?.let { at ->
                    {
                        editing = null
                        viewModel.remove(calendar.calendarId, at)
                    }
                },
        )
    }
}

@Composable
private fun NamedRow(label: CalendarLabel, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.small)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(vertical = 10.dp, horizontal = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(20.dp).clip(CircleShape).background(Color(label.color)))
        Text(label.name, style = MaterialTheme.typography.bodyLarge)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun OtherColors(labels: List<CalendarLabel>, onEdit: (Editing) -> Unit) {
    val others = unnamedColors(labels)
    val full = labels.size >= CalendarLabel.MAX_PER_CALENDAR
    Text(stringResource(Res.string.calendar_colors_others), style = MaterialTheme.typography.titleSmall)
    Text(
        stringResource(Res.string.calendar_colors_others_hint),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    FlowRow {
        others.filter { it.index != null || !full }.forEach { other ->
            ColorDot(other.color, onClick = {
                val label = other.index?.let(labels::get) ?: CalendarLabel("", "", other.color)
                onEdit(Editing(other.index, label))
            })
        }
    }
    if (!full) {
        OutlinedButton(onClick = { onEdit(Editing(null, CalendarLabel("", "", others.firstColor()))) }) {
            Text(stringResource(Res.string.calendar_labels_add))
        }
    }
}

private fun List<UnnamedColor>.firstColor(): Int = firstOrNull()?.color ?: DEFAULT_COLOR

private const val DEFAULT_COLOR = 0xFF4285F4.toInt()
