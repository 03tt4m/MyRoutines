package it.matteopinna.myroutines.notifications.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import it.matteopinna.myroutines.core.time.MINUTES_PER_DAY
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.notifications.domain.ReminderAnchor
import it.matteopinna.myroutines.notifications.domain.ReminderLabels
import it.matteopinna.myroutines.notifications.domain.ReminderSpec
import it.matteopinna.myroutines.notifications.resources.Res
import it.matteopinna.myroutines.notifications.resources.reminder_custom
import it.matteopinna.myroutines.notifications.resources.reminder_important
import it.matteopinna.myroutines.notifications.resources.reminder_important_hint
import org.jetbrains.compose.resources.stringResource

/** Value of the preset selection when the amount is typed by hand. */
internal const val CUSTOM_PRESET = -1

private val TIMED_PRESETS = listOf(0, 5, 10, 15, 30, 60, 120, MINUTES_PER_DAY)
private val DAY_PRESETS = listOf(0, 1, 2, 7)

/** Which date the reminder counts from; shows nothing when there is only one. */
@Composable
internal fun AnchorSelector(
    anchors: List<ReminderAnchor>,
    selected: ReminderAnchor,
    onSelect: (ReminderAnchor) -> Unit,
) {
    if (anchors.size > 1) {
        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
            anchors.forEachIndexed { index, choice ->
                SegmentedButton(
                    selected = choice == selected,
                    onClick = { onSelect(choice) },
                    shape = SegmentedButtonDefaults.itemShape(index, anchors.size),
                    label = { Text(ReminderLabels.anchorLabel(choice)) },
                )
            }
        }
    }
}

/** Ready-made advances, in minutes for timed items and in days for the others, plus the custom one. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun PresetChips(
    anchor: ReminderAnchor,
    isTimed: Boolean,
    selected: Int,
    atMinute: Int,
    defaultMinute: Int,
    onSelect: (Int) -> Unit,
) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item),
        verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.tight),
    ) {
        val presets = if (isTimed) TIMED_PRESETS else DAY_PRESETS
        presets.forEach { value ->
            val spec = ReminderSpec(anchor, if (isTimed) value else value * MINUTES_PER_DAY, atMinute)
            val label = ReminderLabels.describe(spec, isTimed, defaultMinute)
            FilterChip(
                selected = selected == value,
                onClick = { onSelect(value) },
                label = { Text(if (isTimed) label else label.substringBefore(" alle ")) },
            )
        }
        FilterChip(
            selected = selected == CUSTOM_PRESET,
            onClick = { onSelect(CUSTOM_PRESET) },
            label = { Text(stringResource(Res.string.reminder_custom)) },
        )
    }
}

/** Switch that marks the reminder as important. */
@Composable
internal fun ImportantReminderRow(checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(stringResource(Res.string.reminder_important), style = MaterialTheme.typography.bodyLarge)
            Text(
                stringResource(Res.string.reminder_important_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
