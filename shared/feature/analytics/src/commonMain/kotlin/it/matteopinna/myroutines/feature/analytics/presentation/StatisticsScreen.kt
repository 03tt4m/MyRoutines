package it.matteopinna.myroutines.feature.analytics.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.draw.clip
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
import it.matteopinna.myroutines.designsystem.theme.labelColor
import it.matteopinna.myroutines.feature.analytics.domain.Level
import it.matteopinna.myroutines.feature.analytics.domain.PeriodKind
import it.matteopinna.myroutines.feature.analytics.domain.Report
import it.matteopinna.myroutines.feature.analytics.domain.Slice
import it.matteopinna.myroutines.feature.analytics.domain.StatisticsPreset
import it.matteopinna.myroutines.feature.analytics.domain.StatisticsSection
import it.matteopinna.myroutines.feature.analytics.resources.Res
import it.matteopinna.myroutines.feature.analytics.resources.breakdown_all
import it.matteopinna.myroutines.feature.analytics.resources.breakdown_back
import it.matteopinna.myroutines.feature.analytics.resources.breakdown_empty
import it.matteopinna.myroutines.feature.analytics.resources.breakdown_no_category
import it.matteopinna.myroutines.feature.analytics.resources.breakdown_no_project
import it.matteopinna.myroutines.feature.analytics.resources.breakdown_sessions
import it.matteopinna.myroutines.feature.analytics.resources.cause_row
import it.matteopinna.myroutines.feature.analytics.resources.compared_with
import it.matteopinna.myroutines.feature.analytics.resources.compared_with_partial
import it.matteopinna.myroutines.feature.analytics.resources.custom_from
import it.matteopinna.myroutines.feature.analytics.resources.custom_to
import it.matteopinna.myroutines.feature.analytics.resources.delta_less
import it.matteopinna.myroutines.feature.analytics.resources.delta_more
import it.matteopinna.myroutines.feature.analytics.resources.delta_same
import it.matteopinna.myroutines.feature.analytics.resources.empty
import it.matteopinna.myroutines.feature.analytics.resources.focus_causes
import it.matteopinna.myroutines.feature.analytics.resources.focus_longest
import it.matteopinna.myroutines.feature.analytics.resources.focus_median
import it.matteopinna.myroutines.feature.analytics.resources.focus_none
import it.matteopinna.myroutines.feature.analytics.resources.focus_outcomes
import it.matteopinna.myroutines.feature.analytics.resources.focus_rate
import it.matteopinna.myroutines.feature.analytics.resources.focus_sessions
import it.matteopinna.myroutines.feature.analytics.resources.go_next
import it.matteopinna.myroutines.feature.analytics.resources.go_previous
import it.matteopinna.myroutines.feature.analytics.resources.go_today
import it.matteopinna.myroutines.feature.analytics.resources.goals_changes
import it.matteopinna.myroutines.feature.analytics.resources.goals_completed
import it.matteopinna.myroutines.feature.analytics.resources.goals_row
import it.matteopinna.myroutines.feature.analytics.resources.insight_dismiss
import it.matteopinna.myroutines.feature.analytics.resources.insight_mute
import it.matteopinna.myroutines.feature.analytics.resources.insight_why
import it.matteopinna.myroutines.feature.analytics.resources.insights_hidden
import it.matteopinna.myroutines.feature.analytics.resources.insights_hide
import it.matteopinna.myroutines.feature.analytics.resources.insights_muted
import it.matteopinna.myroutines.feature.analytics.resources.insights_none
import it.matteopinna.myroutines.feature.analytics.resources.insights_show
import it.matteopinna.myroutines.feature.analytics.resources.insights_unmute
import it.matteopinna.myroutines.feature.analytics.resources.layout_customize
import it.matteopinna.myroutines.feature.analytics.resources.layout_hint
import it.matteopinna.myroutines.feature.analytics.resources.layout_preset_essential
import it.matteopinna.myroutines.feature.analytics.resources.layout_preset_full
import it.matteopinna.myroutines.feature.analytics.resources.layout_title
import it.matteopinna.myroutines.feature.analytics.resources.plan_estimates
import it.matteopinna.myroutines.feature.analytics.resources.plan_late
import it.matteopinna.myroutines.feature.analytics.resources.plan_missed
import it.matteopinna.myroutines.feature.analytics.resources.plan_none
import it.matteopinna.myroutines.feature.analytics.resources.plan_overrun_row
import it.matteopinna.myroutines.feature.analytics.resources.plan_overruns
import it.matteopinna.myroutines.feature.analytics.resources.plan_realism
import it.matteopinna.myroutines.feature.analytics.resources.plan_tasks
import it.matteopinna.myroutines.feature.analytics.resources.plan_time
import it.matteopinna.myroutines.feature.analytics.resources.reviews_rating
import it.matteopinna.myroutines.feature.analytics.resources.reviews_row
import it.matteopinna.myroutines.feature.analytics.resources.routine_detail
import it.matteopinna.myroutines.feature.analytics.resources.routine_row
import it.matteopinna.myroutines.feature.analytics.resources.section_breakdown
import it.matteopinna.myroutines.feature.analytics.resources.section_focus
import it.matteopinna.myroutines.feature.analytics.resources.section_goals
import it.matteopinna.myroutines.feature.analytics.resources.section_heatmap
import it.matteopinna.myroutines.feature.analytics.resources.section_insights
import it.matteopinna.myroutines.feature.analytics.resources.section_plan
import it.matteopinna.myroutines.feature.analytics.resources.section_reviews
import it.matteopinna.myroutines.feature.analytics.resources.section_routines
import it.matteopinna.myroutines.feature.analytics.resources.section_timeline
import it.matteopinna.myroutines.feature.analytics.resources.tile_active_days
import it.matteopinna.myroutines.feature.analytics.resources.tile_active_days_value
import it.matteopinna.myroutines.feature.analytics.resources.tile_daily
import it.matteopinna.myroutines.feature.analytics.resources.tile_daily_median
import it.matteopinna.myroutines.feature.analytics.resources.tile_focus
import it.matteopinna.myroutines.feature.analytics.resources.tile_interruptions
import it.matteopinna.myroutines.feature.analytics.resources.tile_tasks
import it.matteopinna.myroutines.feature.analytics.resources.tile_tracked
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

private val CONTENT_MAX_WIDTH = 920.dp
private val TILE_MIN_WIDTH = 150.dp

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

private fun StatisticsSection.label(): StringResource =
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

private fun LazyListScope.content(state: StatisticsUiState, viewModel: StatisticsViewModel) {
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

@Composable
private fun Card(content: @Composable () -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .padding(AppTheme.spacing.cardPadding),
        verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.item),
    ) { content() }
}

// --- Tiles -----------------------------------------------------------------------------------------------

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Tiles(report: Report) {
    val now = report.totals
    val before = report.previousTotals
    FlowRow(
        Modifier.padding(top = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item),
        verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.item),
    ) {
        Tile(
            stringResource(Res.string.tile_tracked),
            durationText(now.trackedMs),
            timeDelta(now.trackedMs, before.trackedMs),
        )
        Tile(stringResource(Res.string.tile_focus), durationText(now.focusMs), timeDelta(now.focusMs, before.focusMs))
        Tile(
            stringResource(Res.string.tile_daily),
            durationText(now.dailyMeanMs),
            stringResource(Res.string.tile_daily_median, durationText(now.dailyMedianMs)),
        )
        Tile(
            stringResource(Res.string.tile_tasks),
            now.tasksDone.toString(),
            countDelta(now.tasksDone, before.tasksDone),
        )
        Tile(
            stringResource(Res.string.tile_interruptions),
            now.interruptions.toString(),
            countDelta(now.interruptions, before.interruptions, lessIsBetter = true),
        )
        Tile(
            stringResource(Res.string.tile_active_days),
            stringResource(Res.string.tile_active_days_value, now.activeDays, report.period.days),
            countDelta(now.activeDays, before.activeDays),
        )
    }
    val previousLabel = report.previous.label(report.period.end)
    Text(
        stringResource(
            if (report.previousIsPartial) Res.string.compared_with_partial else Res.string.compared_with,
            previousLabel,
        ),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(top = 8.dp),
    )
}

private class Delta(
    val text: String,
    val color: androidx.compose.ui.graphics.Color?,
)

@Composable
private fun timeDelta(
    now: Long,
    before: Long,
): Delta = delta(now - before, durationText(kotlin.math.abs(now - before)), false)

@Composable
private fun countDelta(now: Int, before: Int, lessIsBetter: Boolean = false): Delta =
    delta((now - before).toLong(), kotlin.math.abs(now - before).toString(), lessIsBetter)

/** Colour only when the direction means something: more focus is good, more interruptions is not. */
@Composable
private fun delta(diff: Long, amount: String, lessIsBetter: Boolean): Delta {
    val semantic = AppTheme.semanticColors
    return when {
        diff == 0L -> {
            Delta(stringResource(Res.string.delta_same), null)
        }

        diff > 0 -> {
            Delta(
                stringResource(Res.string.delta_more, amount),
                if (lessIsBetter) semantic.negative else semantic.positive,
            )
        }

        else -> {
            Delta(
                stringResource(Res.string.delta_less, amount),
                if (lessIsBetter) semantic.positive else semantic.negative,
            )
        }
    }
}

@Composable
private fun Tile(label: String, value: String, delta: Delta) = Tile(label, value, delta.text, delta.color)

@Composable
private fun Tile(label: String, value: String, note: String, noteColor: androidx.compose.ui.graphics.Color? = null) {
    Column(
        Modifier
            .widthIn(min = TILE_MIN_WIDTH)
            .clip(MaterialTheme.shapes.medium)
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .padding(AppTheme.spacing.cardPadding),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.titleLarge)
        Text(
            note,
            style = MaterialTheme.typography.bodySmall,
            color =
                noteColor ?: MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

// --- Insights --------------------------------------------------------------------------------------------

@Composable
private fun InsightsSection(state: StatisticsUiState, viewModel: StatisticsViewModel) {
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
private fun BreakdownSection(state: StatisticsUiState, viewModel: StatisticsViewModel) {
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

@Composable
private fun SliceRow(slice: Slice, level: Level, onClick: () -> Unit) {
    val color = slice.color?.let { labelColor(it) } ?: MaterialTheme.colorScheme.outline
    val name =
        slice.name
            ?: stringResource(
                if (level ==
                    Level.CATEGORY
                ) {
                    Res.string.breakdown_no_category
                } else {
                    Res.string.breakdown_no_project
                },
            )
    Column(
        Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.small)
            .then(if (level == Level.SESSION) Modifier else Modifier.clickable(onClick = onClick))
            .padding(vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.tight),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item),
        ) {
            Box(Modifier.size(10.dp).clip(CircleShape).background(color))
            Text(
                name,
                style = MaterialTheme.typography.bodyLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            val detail =
                if (level == Level.SESSION) {
                    slice.activity
                        ?.start
                        ?.date
                        ?.shortLabel()
                        .orEmpty()
                } else {
                    stringResource(Res.string.breakdown_sessions, slice.sessions)
                }
            Text(detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(
                "${durationText(slice.durationMs)} · ${slice.sharePercent}%",
                style = MaterialTheme.typography.bodyMedium,
            )
        }
        ShareBar(slice.sharePercent / 100f, color)
    }
}

// --- Focus, plan, routines, reviews ------------------------------------------------------------------------

@Composable
private fun FocusSection(report: Report) {
    SectionHeader(stringResource(Res.string.section_focus))
    val focus = report.focus
    Card {
        if (focus.sessions == 0) {
            Text(stringResource(Res.string.focus_none), style = MaterialTheme.typography.bodyMedium)
            return@Card
        }
        Text(
            "${durationText(focus.focusMs)} · ${stringResource(Res.string.focus_sessions, focus.sessions)}",
            style = MaterialTheme.typography.titleMedium,
        )
        Text(
            "${stringResource(
                Res.string.focus_median,
                durationText(focus.medianSessionMs),
            )} · ${stringResource(Res.string.focus_longest, durationText(focus.longestSessionMs))}",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        focus.interruptionsPerHourTenths?.let {
            Text(stringResource(Res.string.focus_rate, tenthsText(it)), style = MaterialTheme.typography.bodyMedium)
        }
        if (focus.outcomes.isNotEmpty()) {
            Text(stringResource(Res.string.focus_outcomes), style = MaterialTheme.typography.labelLarge)
            focus.outcomes.entries.sortedByDescending { it.value }.forEach { (outcome, count) ->
                Line(stringResource(outcome.label()), count.toString())
            }
        }
        if (focus.causes.isNotEmpty()) {
            Text(stringResource(Res.string.focus_causes), style = MaterialTheme.typography.labelLarge)
            val total = focus.causes.sumOf { it.count }.coerceAtLeast(1)
            focus.causes.forEach { cause ->
                Line(
                    stringResource(cause.cause.label()),
                    stringResource(Res.string.cause_row, cause.count, durationText(cause.durationMs)),
                )
                ShareBar(cause.count / total.toFloat(), AppTheme.semanticColors.warning)
            }
        }
    }
}

@Composable
private fun PlanSection(report: Report) {
    SectionHeader(stringResource(Res.string.section_plan))
    val plan = report.plan
    Card {
        if (plan.plannedTasks == 0 && plan.plannedMs == 0L && plan.estimatedTasks == 0) {
            Text(stringResource(Res.string.plan_none), style = MaterialTheme.typography.bodyMedium)
            return@Card
        }
        if (plan.plannedMs > 0) {
            Text(
                stringResource(
                    Res.string.plan_time,
                    durationText(plan.plannedMs),
                    durationText(plan.trackedOnPlannedDaysMs),
                    plan.plannedDays,
                ),
                style = MaterialTheme.typography.bodyMedium,
            )
            plan.realismPercent?.let {
                Text(stringResource(Res.string.plan_realism, it), style = MaterialTheme.typography.titleMedium)
                ShareBar(it / 100f, AppTheme.semanticColors.neutral)
            }
        }
        if (plan.plannedTasks > 0) {
            Text(
                stringResource(Res.string.plan_tasks, plan.plannedTasksDone, plan.plannedTasks),
                style = MaterialTheme.typography.bodyMedium,
            )
        }
        if (plan.missedTasks >
            0
        ) {
            Text(
                stringResource(Res.string.plan_missed, plan.missedTasks),
                style = MaterialTheme.typography.bodyMedium,
            )
        }
        if (plan.lateTasks >
            0
        ) {
            Text(stringResource(Res.string.plan_late, plan.lateTasks), style = MaterialTheme.typography.bodyMedium)
        }
        plan.estimateMedianPercent?.let {
            Text(
                stringResource(Res.string.plan_estimates, it, plan.estimatedTasks),
                style = MaterialTheme.typography.bodyMedium,
            )
        }
        if (plan.overruns.isNotEmpty()) {
            Text(stringResource(Res.string.plan_overruns), style = MaterialTheme.typography.labelLarge)
            plan.overruns.forEach {
                Line(
                    it.title,
                    stringResource(
                        Res.string.plan_overrun_row,
                        durationText(it.estimateMinutes * 60_000L),
                        durationText(it.actualMinutes * 60_000L),
                    ),
                )
            }
        }
    }
}

@Composable
private fun RoutinesSection(report: Report) {
    SectionHeader(stringResource(Res.string.section_routines))
    Card {
        report.routines.forEach { routine ->
            Line(routine.title, stringResource(Res.string.routine_row, routine.completed, routine.runs))
            ShareBar(routine.completionPercent / 100f, AppTheme.semanticColors.positive)
            if (routine.partial + routine.missed > 0) {
                Text(
                    stringResource(Res.string.routine_detail, routine.partial, routine.missed),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun GoalsSection(report: Report) {
    SectionHeader(stringResource(Res.string.section_goals))
    val goals = report.goals
    Card {
        Text(
            stringResource(Res.string.goals_row, goals.active, goals.completed.size, goals.abandoned),
            style = MaterialTheme.typography.bodyMedium,
        )
        goals.completed.forEach { Line(it, stringResource(Res.string.goals_completed)) }
        if (goals.resized + goals.paused > 0) {
            Text(
                stringResource(Res.string.goals_changes, goals.resized, goals.paused),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        goals.milestones.forEach { Line(it.title, it.goalTitle) }
    }
}

@Composable
private fun ReviewsSection(report: Report) {
    SectionHeader(stringResource(Res.string.section_reviews))
    val reviews = report.reviews
    Card {
        Text(
            stringResource(Res.string.reviews_row, reviews.closedDays, reviews.skippedDays),
            style = MaterialTheme.typography.bodyMedium,
        )
        reviews.averageRatingTenths?.let {
            Text(stringResource(Res.string.reviews_rating, tenthsText(it)), style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
private fun Line(title: String, detail: String) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(
            title,
            style = MaterialTheme.typography.bodyLarge,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Text(
            detail,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 8.dp),
        )
    }
}
