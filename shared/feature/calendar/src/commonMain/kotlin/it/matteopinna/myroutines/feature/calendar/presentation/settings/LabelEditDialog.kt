package it.matteopinna.myroutines.feature.calendar.presentation.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import it.matteopinna.myroutines.core.calendar.CalendarLabel
import it.matteopinna.myroutines.core.calendar.CalendarLabelPalette
import it.matteopinna.myroutines.designsystem.component.TextButton
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.calendar.resources.Res
import it.matteopinna.myroutines.feature.calendar.resources.calendar_colors_cancel
import it.matteopinna.myroutines.feature.calendar.resources.calendar_colors_hex
import it.matteopinna.myroutines.feature.calendar.resources.calendar_label_name
import it.matteopinna.myroutines.feature.calendar.resources.calendar_label_title
import it.matteopinna.myroutines.feature.calendar.resources.calendar_labels_delete
import it.matteopinna.myroutines.feature.calendar.resources.calendar_labels_save
import org.jetbrains.compose.resources.stringResource

/** Name and colour of one label; [onDelete] is null for a new one. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun LabelEditDialog(
    label: CalendarLabel,
    projects: List<LabelProject>,
    chosen: Set<String>,
    onProjects: (Set<String>) -> Unit,
    onDismiss: () -> Unit,
    onSave: (CalendarLabel) -> Unit,
    onDelete: (() -> Unit)?,
) {
    var name by remember { mutableStateOf(label.name) }
    var code by remember { mutableStateOf(colorCode(label.color)) }
    val color = parseColorCode(code)
    var picked by remember { mutableStateOf(chosen) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.calendar_label_title)) },
        text = {
            Column(
                Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.item),
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(CalendarLabel.MAX_NAME) },
                    label = { Text(stringResource(Res.string.calendar_label_name)) },
                    singleLine = true,
                )
                FlowRow {
                    CalendarLabelPalette.colors.forEach {
                        ColorDot(it, onClick = { code = colorCode(it) }, chosen = it == color)
                    }
                }
                OutlinedTextField(
                    value = code,
                    onValueChange = { code = it },
                    label = { Text(stringResource(Res.string.calendar_colors_hex)) },
                    isError = color == null,
                    singleLine = true,
                )
                // A new label gets its id from Google: projects are chosen once it is saved.
                if (label.id.isNotBlank()) LabelProjectChips(projects, picked) { picked = it }
                if (onDelete != null) {
                    TextButton(onClick = onDelete) { Text(stringResource(Res.string.calendar_labels_delete)) }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    if (color != null) {
                        if (picked != chosen) onProjects(picked)
                        onSave(label.copy(name = name.trim(), color = color))
                    }
                },
                enabled = color != null && name.isNotBlank(),
            ) { Text(stringResource(Res.string.calendar_labels_save)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(Res.string.calendar_colors_cancel)) } },
    )
}
