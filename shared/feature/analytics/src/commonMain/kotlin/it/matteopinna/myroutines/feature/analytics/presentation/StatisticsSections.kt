package it.matteopinna.myroutines.feature.analytics.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.analytics.domain.Report
import it.matteopinna.myroutines.feature.analytics.resources.Res
import it.matteopinna.myroutines.feature.analytics.resources.compared_with
import it.matteopinna.myroutines.feature.analytics.resources.compared_with_partial
import it.matteopinna.myroutines.feature.analytics.resources.delta_less
import it.matteopinna.myroutines.feature.analytics.resources.delta_more
import it.matteopinna.myroutines.feature.analytics.resources.delta_same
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
