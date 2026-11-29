package it.matteopinna.myroutines.feature.analytics.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import it.matteopinna.myroutines.designsystem.component.SectionHeader
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.designsystem.theme.labelColor
import it.matteopinna.myroutines.feature.analytics.domain.Level
import it.matteopinna.myroutines.feature.analytics.domain.Report
import it.matteopinna.myroutines.feature.analytics.domain.Slice
import it.matteopinna.myroutines.feature.analytics.resources.Res
import it.matteopinna.myroutines.feature.analytics.resources.breakdown_all
import it.matteopinna.myroutines.feature.analytics.resources.breakdown_back
import it.matteopinna.myroutines.feature.analytics.resources.breakdown_empty
import it.matteopinna.myroutines.feature.analytics.resources.breakdown_no_category
import it.matteopinna.myroutines.feature.analytics.resources.breakdown_no_project
import it.matteopinna.myroutines.feature.analytics.resources.breakdown_sessions
import it.matteopinna.myroutines.feature.analytics.resources.compared_with
import it.matteopinna.myroutines.feature.analytics.resources.compared_with_partial
import it.matteopinna.myroutines.feature.analytics.resources.delta_less
import it.matteopinna.myroutines.feature.analytics.resources.delta_more
import it.matteopinna.myroutines.feature.analytics.resources.delta_same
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
import it.matteopinna.myroutines.feature.analytics.resources.tile_active_days
import it.matteopinna.myroutines.feature.analytics.resources.tile_active_days_value
import it.matteopinna.myroutines.feature.analytics.resources.tile_daily
import it.matteopinna.myroutines.feature.analytics.resources.tile_daily_median
import it.matteopinna.myroutines.feature.analytics.resources.tile_focus
import it.matteopinna.myroutines.feature.analytics.resources.tile_interruptions
import it.matteopinna.myroutines.feature.analytics.resources.tile_tasks
import it.matteopinna.myroutines.feature.analytics.resources.tile_tracked
import org.jetbrains.compose.resources.stringResource

// Cards of the Statistics page: tiles, insights, breakdown, Focus, plan against reality, routines, goals, reviews.

@Composable
internal fun Card(content: @Composable () -> Unit) {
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
internal fun Tiles(report: Report) {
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
