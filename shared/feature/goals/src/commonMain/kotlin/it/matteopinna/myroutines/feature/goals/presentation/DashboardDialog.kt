package it.matteopinna.myroutines.feature.goals.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import it.matteopinna.myroutines.designsystem.component.LayoutPreset
import it.matteopinna.myroutines.designsystem.component.SectionLayoutDialog
import it.matteopinna.myroutines.designsystem.component.TextButton
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.goals.domain.GoalDashboard
import it.matteopinna.myroutines.feature.goals.domain.GoalDashboardPreset
import it.matteopinna.myroutines.feature.goals.domain.GoalKind
import it.matteopinna.myroutines.feature.goals.domain.GoalWidget
import it.matteopinna.myroutines.feature.goals.resources.Res
import it.matteopinna.myroutines.feature.goals.resources.dashboard_apply_all
import it.matteopinna.myroutines.feature.goals.resources.dashboard_hint
import it.matteopinna.myroutines.feature.goals.resources.dashboard_not_here
import it.matteopinna.myroutines.feature.goals.resources.dashboard_preset_essential
import it.matteopinna.myroutines.feature.goals.resources.dashboard_preset_full
import it.matteopinna.myroutines.feature.goals.resources.dashboard_reset
import it.matteopinna.myroutines.feature.goals.resources.dashboard_this_goal
import it.matteopinna.myroutines.feature.goals.resources.dashboard_title
import it.matteopinna.myroutines.feature.goals.resources.section_entries
import it.matteopinna.myroutines.feature.goals.resources.section_events
import it.matteopinna.myroutines.feature.goals.resources.section_forecast
import it.matteopinna.myroutines.feature.goals.resources.section_history
import it.matteopinna.myroutines.feature.goals.resources.section_levels
import it.matteopinna.myroutines.feature.goals.resources.section_links
import it.matteopinna.myroutines.feature.goals.resources.section_milestones
import it.matteopinna.myroutines.feature.goals.resources.section_notes
import it.matteopinna.myroutines.feature.goals.resources.section_pace
import it.matteopinna.myroutines.feature.goals.resources.section_subgoals
import it.matteopinna.myroutines.feature.goals.resources.section_trend
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/** Shows, hides and orders the blocks of a goal page. Each change is saved at once, for this goal only. */
@Composable
internal fun DashboardDialog(
    dashboard: GoalDashboard,
    kind: GoalKind,
    isOverride: Boolean,
    onChange: (GoalDashboard) -> Unit,
    onApplyToAll: () -> Unit,
    onReset: () -> Unit,
    onDismiss: () -> Unit,
) {
    val notHere = stringResource(Res.string.dashboard_not_here)
    val hint =
        if (isOverride) {
            stringResource(Res.string.dashboard_this_goal) + "\n" + stringResource(Res.string.dashboard_hint)
        } else {
            stringResource(Res.string.dashboard_hint)
        }
    SectionLayoutDialog(
        title = stringResource(Res.string.dashboard_title),
        hint = hint,
        layout = dashboard.layout,
        presets =
            GoalDashboardPreset.entries.map {
                LayoutPreset(stringResource(it.label()), GoalDashboard.of(it).layout)
            },
        label = { stringResource(it.label()) },
        note = { if (it.appliesTo(kind)) null else notHere },
        onChange = { onChange(GoalDashboard(it)) },
        onDismiss = onDismiss,
        footer = {
            Row(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
                TextButton(onClick = onReset, enabled = isOverride) {
                    Text(stringResource(Res.string.dashboard_reset))
                }
                TextButton(onClick = onApplyToAll, enabled = isOverride) {
                    Text(stringResource(Res.string.dashboard_apply_all))
                }
            }
        },
    )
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
        GoalWidget.NOTES -> Res.string.section_notes
        GoalWidget.PACE -> Res.string.section_pace
        GoalWidget.LEVELS -> Res.string.section_levels
    }
