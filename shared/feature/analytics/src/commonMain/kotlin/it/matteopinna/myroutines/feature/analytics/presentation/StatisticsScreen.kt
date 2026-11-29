package it.matteopinna.myroutines.feature.analytics.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import it.matteopinna.myroutines.core.layout.SectionLayout
import it.matteopinna.myroutines.designsystem.component.DatePickDialog
import it.matteopinna.myroutines.designsystem.component.EmptyState
import it.matteopinna.myroutines.designsystem.component.LayoutPreset
import it.matteopinna.myroutines.designsystem.component.PageHeader
import it.matteopinna.myroutines.designsystem.component.SectionHeader
import it.matteopinna.myroutines.designsystem.component.SectionLayoutDialog
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.analytics.domain.PeriodKind
import it.matteopinna.myroutines.feature.analytics.domain.StatisticsPreset
import it.matteopinna.myroutines.feature.analytics.domain.StatisticsSection
import it.matteopinna.myroutines.feature.analytics.resources.Res
import it.matteopinna.myroutines.feature.analytics.resources.custom_from
import it.matteopinna.myroutines.feature.analytics.resources.custom_to
import it.matteopinna.myroutines.feature.analytics.resources.empty
import it.matteopinna.myroutines.feature.analytics.resources.go_next
import it.matteopinna.myroutines.feature.analytics.resources.go_previous
import it.matteopinna.myroutines.feature.analytics.resources.go_today
import it.matteopinna.myroutines.feature.analytics.resources.layout_customize
import it.matteopinna.myroutines.feature.analytics.resources.layout_hint
import it.matteopinna.myroutines.feature.analytics.resources.layout_preset_essential
import it.matteopinna.myroutines.feature.analytics.resources.layout_preset_full
import it.matteopinna.myroutines.feature.analytics.resources.layout_title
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

    Box(modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PeriodBar(state: StatisticsUiState, viewModel: StatisticsViewModel) {
    var picking by rememberSaveable { mutableStateOf<Boolean?>(null) }
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item),
        verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.tight),
    ) {
        PeriodKind.entries.forEach { kind ->
            FilterChip(
                selected = state.period.kind == kind,
                onClick = { viewModel.selectKind(kind) },
                label = { Text(stringResource(kind.label())) },
            )
        }
    }
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        OutlinedButton(onClick = viewModel::goToday) { Text(stringResource(Res.string.go_today)) }
        IconButton(onClick = { viewModel.shift(-1) }) {
            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, stringResource(Res.string.go_previous))
        }
        IconButton(onClick = { viewModel.shift(1) }, enabled = state.canGoForward) {
            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, stringResource(Res.string.go_next))
        }
        Text(
            state.period.label(state.today),
            style = MaterialTheme.typography.titleMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f).padding(start = 8.dp),
        )
    }
    if (state.period.kind == PeriodKind.CUSTOM) {
        Row(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
            TextButton(onClick = { picking = true }) {
                Text(stringResource(Res.string.custom_from, state.period.start.shortLabel(true)))
            }
            TextButton(onClick = { picking = false }) {
                Text(stringResource(Res.string.custom_to, state.period.end.shortLabel(true)))
            }
        }
    }
    picking?.let { isStart ->
        DatePickDialog(
            initial = if (isStart) state.period.start else state.period.end,
            onDismiss = { picking = null },
            onConfirm = { day ->
                if (isStart) {
                    viewModel.setCustom(day, maxOf(day, state.period.end))
                } else {
                    viewModel.setCustom(minOf(day, state.period.start), day)
                }
                picking = null
            },
        )
    }
}

internal fun LazyListScope.content(state: StatisticsUiState, viewModel: StatisticsViewModel) {
    val report = state.report
    item(key = "tiles") { Tiles(report) }
    state.layout.visible.forEach { section ->
        when (section) {
            StatisticsSection.INSIGHTS -> {
                item(key = "insights") { InsightsSection(state, viewModel) }
            }

            StatisticsSection.TIMELINE -> {
                item(key = "timeline") {
                    SectionHeader(stringResource(Res.string.section_timeline))
                    Card { TimelineChart(report.timeline) }
                }
            }

            StatisticsSection.BREAKDOWN -> {
                item(key = "breakdown") { BreakdownSection(state, viewModel) }
            }

            StatisticsSection.HEATMAP -> {
                item(key = "heatmap") {
                    SectionHeader(stringResource(Res.string.section_heatmap))
                    Card { HeatmapChart(report.heatmap) }
                }
            }

            StatisticsSection.FOCUS -> {
                item(key = "focus") { FocusSection(report) }
            }

            StatisticsSection.PLAN -> {
                item(key = "plan") { PlanSection(report) }
            }

            StatisticsSection.ROUTINES -> {
                if (report.routines.isNotEmpty()) item(key = "routines") { RoutinesSection(report) }
            }

            StatisticsSection.GOALS -> {
                if (!report.goals.isEmpty) item(key = "goals") { GoalsSection(report) }
            }

            StatisticsSection.REVIEWS -> {
                val reviewed = report.reviews.closedDays + report.reviews.skippedDays > 0
                if (reviewed) item(key = "reviews") { ReviewsSection(report) }
            }
        }
    }
}
