package it.matteopinna.myroutines.feature.analytics.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import it.matteopinna.myroutines.designsystem.component.SectionHeader
import it.matteopinna.myroutines.designsystem.component.TextButton
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.analytics.domain.Level
import it.matteopinna.myroutines.feature.analytics.resources.Res
import it.matteopinna.myroutines.feature.analytics.resources.breakdown_all
import it.matteopinna.myroutines.feature.analytics.resources.breakdown_back
import it.matteopinna.myroutines.feature.analytics.resources.breakdown_empty
import it.matteopinna.myroutines.feature.analytics.resources.breakdown_no_category
import it.matteopinna.myroutines.feature.analytics.resources.breakdown_no_project
import it.matteopinna.myroutines.feature.analytics.resources.insights_none
import it.matteopinna.myroutines.feature.analytics.resources.section_breakdown
import it.matteopinna.myroutines.feature.analytics.resources.section_insights
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun InsightsSection(state: StatisticsUiState, viewModel: StatisticsViewModel) {
    SectionHeader(stringResource(Res.string.section_insights))
    val settings = state.settings
    if (!settings.enabled) {
        HiddenInsights { viewModel.setInsightsEnabled(true) }
        return
    }
    Column(verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
        if (state.insights.isEmpty()) {
            Text(
                stringResource(Res.string.insights_none),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        state.insights.forEach { insight ->
            InsightCard(insight, onDismiss = { viewModel.dismiss(insight) }, onMute = { viewModel.mute(insight.type) })
        }
        InsightsFooter(
            mutedCount = settings.mutedTypes.size,
            onUnmute = { viewModel.unmuteAll(settings.mutedTypes) },
            onHide = { viewModel.setInsightsEnabled(false) },
        )
    }
}

// --- Breakdown -------------------------------------------------------------------------------------------

@Composable
internal fun BreakdownSection(state: StatisticsUiState, viewModel: StatisticsViewModel) {
    SectionHeader(stringResource(Res.string.section_breakdown))
    val path = state.path
    Card {
        Row(verticalAlignment = Alignment.CenterVertically) {
            val trail =
                listOfNotNull(
                    path.category?.let { it.name ?: stringResource(Res.string.breakdown_no_category) },
                    path.project?.let {
                        it.name
                            ?: stringResource(Res.string.breakdown_no_project)
                    },
                    path.item?.name,
                )
            Text(
                (listOf(stringResource(Res.string.breakdown_all)) + trail).joinToString(" › "),
                style = MaterialTheme.typography.labelLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            if (path.level != Level.CATEGORY) {
                TextButton(onClick = viewModel::drillBack) { Text(stringResource(Res.string.breakdown_back)) }
            }
        }
        if (state.slices.isEmpty()) {
            Text(stringResource(Res.string.breakdown_empty), style = MaterialTheme.typography.bodyMedium)
        }
        state.slices.forEach { slice -> SliceRow(slice, path.level, onClick = { viewModel.drill(slice) }) }
    }
}
