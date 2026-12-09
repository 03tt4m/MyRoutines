package it.matteopinna.myroutines.feature.calendar.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import it.matteopinna.myroutines.core.time.shortDateLabel
import it.matteopinna.myroutines.designsystem.component.TextButton
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.calendar.domain.ConflictCheck
import it.matteopinna.myroutines.feature.calendar.domain.ConflictConfirmationPolicy
import it.matteopinna.myroutines.feature.calendar.domain.ConflictSeverity
import it.matteopinna.myroutines.feature.calendar.domain.TimeConflict
import it.matteopinna.myroutines.feature.calendar.domain.TimeSlot
import it.matteopinna.myroutines.feature.calendar.resources.Res
import it.matteopinna.myroutines.feature.calendar.resources.cancel
import it.matteopinna.myroutines.feature.calendar.resources.event_conflict_confirm
import it.matteopinna.myroutines.feature.calendar.resources.event_conflict_confirm_text
import it.matteopinna.myroutines.feature.calendar.resources.event_conflict_free
import it.matteopinna.myroutines.feature.calendar.resources.event_conflict_save_anyway
import it.matteopinna.myroutines.feature.calendar.resources.event_conflict_serious
import it.matteopinna.myroutines.feature.calendar.resources.event_overlaps
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.stringResource

/**
 * The draft's clashes (spec §8): serious ones first, in the error colour, then light ones, and the free
 * times the user can move to with one tap.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ConflictPanel(check: ConflictCheck, today: LocalDate, onMove: (TimeSlot) -> Unit) {
    if (check.conflicts.isEmpty()) return
    Column(verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
        val (serious, light) = check.conflicts.partition { it.severity == ConflictSeverity.SERIOUS }
        if (serious.isNotEmpty()) {
            ConflictLine(
                Icons.Rounded.Warning,
                MaterialTheme.colorScheme.error,
                stringResource(Res.string.event_conflict_serious, serious.titles()),
            )
        }
        if (light.isNotEmpty()) {
            ConflictLine(
                Icons.Rounded.Info,
                AppTheme.semanticColors.warning,
                stringResource(Res.string.event_overlaps, light.titles()),
            )
        }
        if (check.alternatives.isNotEmpty()) {
            Text(stringResource(Res.string.event_conflict_free), style = MaterialTheme.typography.labelLarge)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
                check.alternatives.forEach { slot ->
                    AssistChip(onClick = { onMove(slot) }, label = { Text(slotText(slot, today)) })
                }
            }
        }
    }
}

/** Asked before saving over the conflicts selected by [policy]. */
@Composable
internal fun ConflictConfirmDialog(
    check: ConflictCheck,
    policy: ConflictConfirmationPolicy,
    onDismiss: () -> Unit,
    onSave: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.event_conflict_confirm)) },
        text = {
            val titles = policy.confirmedConflicts(check).titles()
            Text(stringResource(Res.string.event_conflict_confirm_text, titles))
        },
        confirmButton = {
            TextButton(onClick = onSave) { Text(stringResource(Res.string.event_conflict_save_anyway)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(Res.string.cancel)) } },
    )
}

@Composable
private fun ConflictLine(icon: ImageVector, tint: Color, text: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item),
    ) {
        Icon(icon, contentDescription = null, tint = tint)
        Text(text, style = MaterialTheme.typography.bodyMedium)
    }
}

private fun List<TimeConflict>.titles(): String = map { it.title }.distinct().joinToString(", ")

private fun slotText(slot: TimeSlot, today: LocalDate): String =
    "${shortDateLabel(slot.start.date, today)}, ${timeText(slot.start.time)}–${timeText(slot.end.time)}"
