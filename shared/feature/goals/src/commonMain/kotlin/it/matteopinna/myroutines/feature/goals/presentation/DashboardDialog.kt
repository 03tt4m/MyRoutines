package it.matteopinna.myroutines.feature.goals.presentation

import androidx.compose.runtime.Composable
import it.matteopinna.myroutines.designsystem.component.LayoutPreset
import it.matteopinna.myroutines.designsystem.component.SectionLayoutDialog
import it.matteopinna.myroutines.feature.goals.domain.GoalDashboard
import it.matteopinna.myroutines.feature.goals.domain.GoalDashboardPreset
import it.matteopinna.myroutines.feature.goals.domain.GoalKind
import it.matteopinna.myroutines.feature.goals.domain.GoalWidget
import it.matteopinna.myroutines.feature.goals.resources.Res
import it.matteopinna.myroutines.feature.goals.resources.dashboard_hint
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
import it.matteopinna.myroutines.feature.goals.resources.section_notes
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
    val notHere = stringResource(Res.string.dashboard_not_here)
    SectionLayoutDialog(
        title = stringResource(Res.string.dashboard_title),
        hint = stringResource(Res.string.dashboard_hint),
        layout = dashboard.layout,
        presets =
            GoalDashboardPreset.entries.map {
                LayoutPreset(stringResource(it.label()), GoalDashboard.of(it).layout)
            },
        label = { stringResource(it.label()) },
        note = { if (it.appliesTo(kind)) null else notHere },
        onChange = { onChange(GoalDashboard(it)) },
        onDismiss = onDismiss,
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
    }
