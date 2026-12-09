package it.matteopinna.myroutines.feature.timer.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import it.matteopinna.myroutines.designsystem.component.TextButton
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.timer.domain.Activity
import it.matteopinna.myroutines.feature.timer.domain.ActivityOutcome
import it.matteopinna.myroutines.feature.timer.domain.TimerPreset
import it.matteopinna.myroutines.feature.timer.resources.Res
import it.matteopinna.myroutines.feature.timer.resources.cancel
import it.matteopinna.myroutines.feature.timer.resources.field_notes
import it.matteopinna.myroutines.feature.timer.resources.interruptions_count
import it.matteopinna.myroutines.feature.timer.resources.log_paused
import it.matteopinna.myroutines.feature.timer.resources.save
import it.matteopinna.myroutines.feature.timer.resources.summary_hide
import it.matteopinna.myroutines.feature.timer.resources.summary_title
import it.matteopinna.myroutines.feature.timer.resources.summary_worked
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Duration.Companion.minutes

@Composable
internal fun Stepper(
    label: StringResource,
    value: Int,
    step: Int,
    max: Int = TimerPreset.MAX_MINUTES,
    unit: Boolean = true,
    onChange: (Int) -> Unit,
) {
    val title = stringResource(label)
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(title, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        FilledTonalIconButton(
            onClick = { onChange((value - step).coerceAtLeast(1)) },
            modifier = Modifier.semantics { contentDescription = "$title −$step" },
        ) { Text("−", style = MaterialTheme.typography.titleMedium) }
        Text(
            if (unit) "$value min" else "$value",
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.padding(horizontal = 12.dp),
        )
        FilledTonalIconButton(
            onClick = { onChange((value + step).coerceAtMost(max)) },
            modifier = Modifier.semantics { contentDescription = "$title +$step" },
        ) { Icon(Icons.Rounded.Add, contentDescription = null) }
    }
}

@Composable
internal fun ToggleRow(title: StringResource, hint: StringResource, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(stringResource(title), style = MaterialTheme.typography.bodyLarge)
            Text(
                stringResource(hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

/** Right after a session: how it went, in two taps (spec §6 Session summary, Early finish). */
@Composable
internal fun SummaryDialog(
    activity: Activity,
    onSave: (ActivityOutcome, String, Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    var outcome by remember(activity.id) { mutableStateOf(activity.outcome) }
    var notes by remember(activity.id) { mutableStateOf(activity.notes) }
    var hide by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.summary_title)) },
        text = {
            Column(
                Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.group),
            ) {
                Text(activity.title, style = MaterialTheme.typography.titleMedium)
                Text(
                    stringResource(Res.string.summary_worked, durationText(activity.duration)),
                    style = MaterialTheme.typography.headlineSmall,
                )
                val details =
                    buildList {
                        if (activity.pause >=
                            1.minutes
                        ) {
                            add(stringResource(Res.string.log_paused, durationText(activity.pause)))
                        }
                        if (activity.interruptions > 0) {
                            add(
                                pluralStringResource(
                                    Res.plurals.interruptions_count,
                                    activity.interruptions,
                                    activity.interruptions,
                                ),
                            )
                        }
                    }
                if (details.isNotEmpty()) {
                    Text(
                        details.joinToString(" · "),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                OutcomeSelector(outcome, onSelected = { outcome = it })
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text(stringResource(Res.string.field_notes)) },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = hide, onCheckedChange = { hide = it })
                    Text(stringResource(Res.string.summary_hide), style = MaterialTheme.typography.bodyMedium)
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onSave(outcome, notes, hide) },
            ) { Text(stringResource(Res.string.save)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(Res.string.cancel)) } },
    )
}
