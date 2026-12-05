package it.matteopinna.myroutines.feature.analytics.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import it.matteopinna.myroutines.designsystem.component.SectionHeader
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.analytics.domain.Level
import it.matteopinna.myroutines.feature.analytics.resources.Res
import it.matteopinna.myroutines.feature.analytics.resources.breakdown_all
import it.matteopinna.myroutines.feature.analytics.resources.breakdown_back
import it.matteopinna.myroutines.feature.analytics.resources.breakdown_empty
import it.matteopinna.myroutines.feature.analytics.resources.breakdown_no_category
import it.matteopinna.myroutines.feature.analytics.resources.breakdown_no_project
import it.matteopinna.myroutines.feature.analytics.resources.insight_dismiss
import it.matteopinna.myroutines.feature.analytics.resources.insight_mute
import it.matteopinna.myroutines.feature.analytics.resources.insight_why
import it.matteopinna.myroutines.feature.analytics.resources.insights_hidden
import it.matteopinna.myroutines.feature.analytics.resources.insights_hide
import it.matteopinna.myroutines.feature.analytics.resources.insights_muted
import it.matteopinna.myroutines.feature.analytics.resources.insights_none
import it.matteopinna.myroutines.feature.analytics.resources.insights_show
import it.matteopinna.myroutines.feature.analytics.resources.insights_unmute
import it.matteopinna.myroutines.feature.analytics.resources.section_breakdown
import it.matteopinna.myroutines.feature.analytics.resources.section_insights
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun InsightsSection(state: StatisticsUiState, viewModel: StatisticsViewModel) {
    SectionHeader(stringResource(Res.string.section_insights))
    val settings = state.settings
    if (!settings.enabled) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                stringResource(Res.string.insights_hidden),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f),
            )
            TextButton(
                onClick = { viewModel.setInsightsEnabled(true) },
            ) { Text(stringResource(Res.string.insights_show)) }
        }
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
            var open by rememberSaveable(insight.type, insight.subject) { mutableStateOf(false) }
            Card {
                Row(
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item),
                ) {
                    Icon(
                        Icons.Rounded.Info,
                        null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp),
                    )
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.tight)) {
                        Text(insight.text(), style = MaterialTheme.typography.bodyLarge)
                        Text(
                            "${stringResource(insight.nature.label())} · ${stringResource(insight.confidence.label())}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        if (open) {
                            Text(
                                insight.explanation(),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    IconButton(onClick = { viewModel.dismiss(insight) }) {
                        Icon(Icons.Rounded.Close, stringResource(Res.string.insight_dismiss))
                    }
                }
                Row {
                    TextButton(onClick = { open = !open }) { Text(stringResource(Res.string.insight_why)) }
                    TextButton(
                        onClick = { viewModel.mute(insight.type) },
                    ) { Text(stringResource(Res.string.insight_mute)) }
                }
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (settings.mutedTypes.isNotEmpty()) {
                Text(
                    stringResource(Res.string.insights_muted, settings.mutedTypes.size),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                TextButton(onClick = { viewModel.unmuteAll(settings.mutedTypes) }) {
                    Text(stringResource(Res.string.insights_unmute))
                }
            }
            Box(Modifier.weight(1f))
            Text(stringResource(Res.string.insights_hide), style = MaterialTheme.typography.labelMedium)
            Switch(checked = true, onCheckedChange = {
                viewModel.setInsightsEnabled(false)
            }, modifier = Modifier.padding(start = 8.dp))
        }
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
