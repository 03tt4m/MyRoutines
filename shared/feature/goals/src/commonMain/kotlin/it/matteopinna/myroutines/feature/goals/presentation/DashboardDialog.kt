package it.matteopinna.myroutines.feature.goals.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import it.matteopinna.myroutines.feature.goals.domain.GoalDashboard
import it.matteopinna.myroutines.feature.goals.domain.GoalDashboardPreset
import it.matteopinna.myroutines.feature.goals.domain.GoalKind
import it.matteopinna.myroutines.feature.goals.domain.GoalWidget
import it.matteopinna.myroutines.feature.goals.resources.Res
import it.matteopinna.myroutines.feature.goals.resources.close
import it.matteopinna.myroutines.feature.goals.resources.dashboard_hint
import it.matteopinna.myroutines.feature.goals.resources.dashboard_move_down
import it.matteopinna.myroutines.feature.goals.resources.dashboard_move_up
import it.matteopinna.myroutines.feature.goals.resources.dashboard_not_here
import it.matteopinna.myroutines.feature.goals.resources.dashboard_preset_essential
import it.matteopinna.myroutines.feature.goals.resources.dashboard_preset_full
import it.matteopinna.myroutines.feature.goals.resources.dashboard_title
import it.matteopinna.myroutines.feature.goals.resources.section_entries
import it.matteopinna.myroutines.feature.goals.resources.section_events
import it.matteopinna.myroutines.feature.goals.resources.section_forecast
import it.matteopinna.myroutines.feature.goals.resources.section_history
import it.matteopinna.myroutines.feature.goals.resources.section_links
import it.matteopinna.myroutines.feature.goals.resources.section_milestones
import it.matteopinna.myroutines.feature.goals.resources.section_subgoals
import it.matteopinna.myroutines.feature.goals.resources.section_trend
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/** Shows, hides and orders the blocks of every goal page. Each change is saved at once. */
@Composable
internal fun DashboardDialog(
    dashboard: GoalDashboard,
    kind: GoalKind,
    onChange: (GoalDashboard) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.dashboard_title)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    stringResource(Res.string.dashboard_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GoalDashboardPreset.entries.forEach { preset ->
                        FilterChip(
                            selected = dashboard.preset == preset,
                            onClick = { onChange(GoalDashboard.of(preset)) },
                            label = { Text(stringResource(preset.label())) },
                        )
                    }
                }
                dashboard.order.forEachIndexed { index, widget ->
                    WidgetRow(
                        widget = widget,
                        shown = widget !in dashboard.hidden,
                        appliesHere = widget.appliesTo(kind),
                        canMoveUp = index > 0,
                        canMoveDown = index < dashboard.order.lastIndex,
                        onMove = { delta -> onChange(dashboard.moved(widget, delta)) },
                        onToggle = { onChange(dashboard.toggled(widget)) },
                    )
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(Res.string.close)) } },
    )
}

@Composable
private fun WidgetRow(
    widget: GoalWidget,
    shown: Boolean,
    appliesHere: Boolean,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    onMove: (Int) -> Unit,
    onToggle: () -> Unit,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(stringResource(widget.label()), style = MaterialTheme.typography.bodyMedium)
            if (!appliesHere) {
                Text(
                    stringResource(Res.string.dashboard_not_here),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        IconButton(onClick = { onMove(-1) }, enabled = canMoveUp) {
            Icon(Icons.Rounded.KeyboardArrowUp, contentDescription = stringResource(Res.string.dashboard_move_up))
        }
        IconButton(onClick = { onMove(1) }, enabled = canMoveDown) {
            Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = stringResource(Res.string.dashboard_move_down))
        }
        Switch(checked = shown, onCheckedChange = { onToggle() })
    }
}

private fun GoalDashboardPreset.label(): StringResource =
    when (this) {
        GoalDashboardPreset.FULL -> Res.string.dashboard_preset_full
        GoalDashboardPreset.ESSENTIAL -> Res.string.dashboard_preset_essential
    }

private fun GoalWidget.label(): StringResource =
    when (this) {
        GoalWidget.FORECAST -> Res.string.section_forecast
        GoalWidget.TREND -> Res.string.section_trend
        GoalWidget.PERIODS -> Res.string.section_history
        GoalWidget.SUBGOALS -> Res.string.section_subgoals
        GoalWidget.MILESTONES -> Res.string.section_milestones
        GoalWidget.LINKS -> Res.string.section_links
        GoalWidget.ENTRIES -> Res.string.section_entries
        GoalWidget.EVENTS -> Res.string.section_events
    }
