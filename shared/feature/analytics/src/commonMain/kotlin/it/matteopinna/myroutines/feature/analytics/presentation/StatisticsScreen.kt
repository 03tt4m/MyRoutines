package it.matteopinna.myroutines.feature.analytics.presentation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import it.matteopinna.myroutines.core.layout.SectionLayout
import it.matteopinna.myroutines.designsystem.component.EmptyState
import it.matteopinna.myroutines.designsystem.component.FilterChip
import it.matteopinna.myroutines.designsystem.component.LayoutPreset
import it.matteopinna.myroutines.designsystem.component.PageHeader
import it.matteopinna.myroutines.designsystem.component.SectionLayoutDialog
import it.matteopinna.myroutines.designsystem.component.TextButton
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.analytics.domain.StatisticsPreset
import it.matteopinna.myroutines.feature.analytics.domain.StatisticsSection
import it.matteopinna.myroutines.feature.analytics.resources.Res
import it.matteopinna.myroutines.feature.analytics.resources.empty
import it.matteopinna.myroutines.feature.analytics.resources.layout_customize
import it.matteopinna.myroutines.feature.analytics.resources.layout_hint
import it.matteopinna.myroutines.feature.analytics.resources.layout_preset_essential
import it.matteopinna.myroutines.feature.analytics.resources.layout_preset_full
import it.matteopinna.myroutines.feature.analytics.resources.layout_title
import it.matteopinna.myroutines.feature.analytics.resources.overlap_once
import it.matteopinna.myroutines.feature.analytics.resources.points_line
import it.matteopinna.myroutines.feature.analytics.resources.section_breakdown
import it.matteopinna.myroutines.feature.analytics.resources.section_focus
import it.matteopinna.myroutines.feature.analytics.resources.section_goals
import it.matteopinna.myroutines.feature.analytics.resources.section_heatmap
import it.matteopinna.myroutines.feature.analytics.resources.section_insights
import it.matteopinna.myroutines.feature.analytics.resources.section_plan
import it.matteopinna.myroutines.feature.analytics.resources.section_reviews
import it.matteopinna.myroutines.feature.analytics.resources.section_routines
import it.matteopinna.myroutines.feature.analytics.resources.section_timeline
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

private val CONTENT_MAX_WIDTH = 920.dp

internal val TILE_MIN_WIDTH = 150.dp

/** Statistics (spec §10): simple on top, deeper below. Everything is computed on this device. */
@Composable
fun StatisticsScreen(title: String, modifier: Modifier = Modifier) {
    val viewModel = koinViewModel<StatisticsViewModel>()
    val state by viewModel.state.collectAsStateWithLifecycle()
    var customizing by rememberSaveable { mutableStateOf(false) }

    Box(modifier.fillMaxSize(), contentAlignment = Alignment.TopStart) {
        Column(
            Modifier
                .widthIn(max = CONTENT_MAX_WIDTH)
                .fillMaxSize()
                .padding(horizontal = AppTheme.spacing.pageHorizontal),
        ) {
            PageHeader(title = title) {
                if (state != null) {
                    TextButton(onClick = { customizing = true }) { Text(stringResource(Res.string.layout_customize)) }
                }
            }
            val current = state ?: return@Column
            PeriodBar(current, viewModel)
            FilterChip(
                shape = MaterialTheme.shapes.small,
                selected = current.countOnce,
                onClick = { viewModel.setCountOnce(!current.countOnce) },
                label = { Text(stringResource(Res.string.overlap_once)) },
            )
            current.points?.let {
                Text(stringResource(Res.string.points_line, it.level, it.total, it.toNextLevel, it.days))
            }
            LazyColumn(Modifier.fillMaxWidth().weight(1f), contentPadding = PaddingValues(bottom = 96.dp)) {
                if (current.report.isEmpty) {
                    item(key = "empty") { EmptyState(stringResource(Res.string.empty)) }
                } else {
                    content(current, viewModel)
                }
            }
            if (customizing) {
                LayoutDialog(current.layout, onChange = viewModel::setLayout, onDismiss = { customizing = false })
            }
        }
    }
}

@Composable
private fun LayoutDialog(
    layout: SectionLayout<StatisticsSection>,
    onChange: (SectionLayout<StatisticsSection>) -> Unit,
    onDismiss: () -> Unit,
) {
    SectionLayoutDialog(
        title = stringResource(Res.string.layout_title),
        hint = stringResource(Res.string.layout_hint),
        layout = layout,
        presets =
            StatisticsPreset.entries.map { preset ->
                LayoutPreset(
                    stringResource(
                        when (preset) {
                            StatisticsPreset.FULL -> Res.string.layout_preset_full
                            StatisticsPreset.ESSENTIAL -> Res.string.layout_preset_essential
                        },
                    ),
                    preset.layout(),
                )
            },
        label = { stringResource(it.label()) },
        onChange = onChange,
        onDismiss = onDismiss,
    )
}

internal fun StatisticsSection.label(): StringResource =
    when (this) {
        StatisticsSection.INSIGHTS -> Res.string.section_insights
        StatisticsSection.TIMELINE -> Res.string.section_timeline
        StatisticsSection.BREAKDOWN -> Res.string.section_breakdown
        StatisticsSection.HEATMAP -> Res.string.section_heatmap
        StatisticsSection.FOCUS -> Res.string.section_focus
        StatisticsSection.PLAN -> Res.string.section_plan
        StatisticsSection.ROUTINES -> Res.string.section_routines
        StatisticsSection.GOALS -> Res.string.section_goals
        StatisticsSection.REVIEWS -> Res.string.section_reviews
    }
