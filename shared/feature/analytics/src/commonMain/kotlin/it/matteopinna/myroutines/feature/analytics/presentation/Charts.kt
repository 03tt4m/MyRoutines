package it.matteopinna.myroutines.feature.analytics.presentation

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.analytics.domain.Granularity
import it.matteopinna.myroutines.feature.analytics.domain.Heatmap
import it.matteopinna.myroutines.feature.analytics.domain.Timeline
import it.matteopinna.myroutines.feature.analytics.resources.Res
import it.matteopinna.myroutines.feature.analytics.resources.chart_heatmap_description
import it.matteopinna.myroutines.feature.analytics.resources.chart_timeline_description
import it.matteopinna.myroutines.feature.analytics.resources.heatmap_less
import it.matteopinna.myroutines.feature.analytics.resources.heatmap_more
import it.matteopinna.myroutines.feature.analytics.resources.legend_focus
import it.matteopinna.myroutines.feature.analytics.resources.legend_other
import org.jetbrains.compose.resources.stringResource

private const val BAR_FILL = 0.7f
private const val OTHER_ALPHA = 0.35f
private const val HEAT_MIN_ALPHA = 0.15f
private const val MAX_DAY_LABELS = 8
private const val HOUR_LABEL_STEP = 6
private val TIMELINE_HEIGHT = 168.dp
private val HEAT_CELL_HEIGHT = 18.dp
private val AXIS_HEIGHT = 18.dp
private val HEAT_LABEL_WIDTH = 32.dp

/** Bars of tracked time, with the Focus part in full accent and the rest lighter. Drawn with Canvas, no library. */
@Composable
internal fun TimelineChart(timeline: Timeline, modifier: Modifier = Modifier) {
    val focusColor = MaterialTheme.colorScheme.primary
    val otherColor = focusColor.copy(alpha = OTHER_ALPHA)
    val gridColor = MaterialTheme.colorScheme.outlineVariant
    val labelStyle = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
    val measurer = rememberTextMeasurer()
    val labels = remember(timeline) { axisLabels(timeline) }
    val maxText = durationText(timeline.maxMs)
    val description = stringResource(Res.string.chart_timeline_description, maxText)

    Column(modifier, verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
        Canvas(Modifier.fillMaxWidth().height(TIMELINE_HEIGHT).semantics { contentDescription = description }) {
            val axis = AXIS_HEIGHT.toPx()
            val top = labelStyle.fontSize.toPx() + 4.dp.toPx()
            val chartHeight = size.height - axis - top
            val slot = size.width / timeline.buckets.size.coerceAtLeast(1)
            val barWidth = (slot * BAR_FILL).coerceAtLeast(2f)
            val max = timeline.maxMs.coerceAtLeast(1)
            val radius = CornerRadius(2.dp.toPx())
            val baseline = top + chartHeight

            drawLine(gridColor, Offset(0f, top), Offset(size.width, top), strokeWidth = 1f)
            drawLine(gridColor, Offset(0f, baseline), Offset(size.width, baseline), strokeWidth = 1f)
            if (timeline.maxMs > 0) drawText(measurer, maxText, Offset(0f, 0f), labelStyle)

            timeline.buckets.forEachIndexed { index, bucket ->
                val x = index * slot + (slot - barWidth) / 2
                val height = chartHeight * bucket.trackedMs / max
                val focusHeight = chartHeight * bucket.focusMs / max
                if (height > 0) drawRoundRect(otherColor, Offset(x, baseline - height), Size(barWidth, height), radius)
                if (focusHeight > 0) {
                    drawRoundRect(focusColor, Offset(x, baseline - focusHeight), Size(barWidth, focusHeight), radius)
                }
                labels[index]?.let { label ->
                    val layout = measurer.measure(label, labelStyle)
                    val left = (x + barWidth / 2 - layout.size.width / 2).coerceIn(0f, size.width - layout.size.width)
                    drawText(layout, topLeft = Offset(left, baseline + 2.dp.toPx()))
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            LegendItem(focusColor, stringResource(Res.string.legend_focus))
            LegendItem(otherColor, stringResource(Res.string.legend_other))
        }
    }
}

/** Sparse labels, so they never overlap: a few hours, weekdays or day numbers, months. */
private fun axisLabels(timeline: Timeline): List<String?> {
    val buckets = timeline.buckets
    val step = (buckets.size + MAX_DAY_LABELS - 1) / MAX_DAY_LABELS
    return buckets.mapIndexed { index, bucket ->
        when (timeline.granularity) {
            Granularity.HOUR -> {
                bucket.hour?.takeIf { it % HOUR_LABEL_STEP == 0 }?.toString()
            }

            Granularity.DAY -> {
                when {
                    buckets.size <= 7 -> bucket.start.dayOfWeek.shortName()
                    index % step == 0 -> bucket.start.day.toString()
                    else -> null
                }
            }

            Granularity.WEEK -> {
                if (index % step == 0) bucket.start.shortLabel() else null
            }

            Granularity.MONTH -> {
                SHORT_MONTHS[bucket.start.month.ordinal]
            }
        }
    }
}

@Composable
internal fun LegendItem(color: Color, text: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.denseRowGap),
    ) {
        Box(Modifier.size(10.dp).clip(CircleShape).background(color))
        Text(text, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** Weekday by hour: the darker the cell, the more time. */
@Composable
internal fun HeatmapChart(heatmap: Heatmap, modifier: Modifier = Modifier) {
    val accent = MaterialTheme.colorScheme.primary
    val empty = MaterialTheme.colorScheme.surfaceContainerHigh
    val labelStyle = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
    val measurer = rememberTextMeasurer()
    val description = stringResource(Res.string.chart_heatmap_description)
    val max = heatmap.maxMs.coerceAtLeast(1)

    Column(modifier, verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
        Canvas(
            Modifier
                .fillMaxWidth()
                .height(HEAT_CELL_HEIGHT * Heatmap.DAYS + AXIS_HEIGHT)
                .semantics { contentDescription = description },
        ) {
            val labelWidth = HEAT_LABEL_WIDTH.toPx()
            val gap = 2.dp.toPx()
            val cellWidth = (size.width - labelWidth) / Heatmap.HOURS
            val cellHeight = HEAT_CELL_HEIGHT.toPx()
            val radius = CornerRadius(3.dp.toPx())
            heatmap.cells.forEachIndexed { day, row ->
                val y = day * cellHeight
                val label = measurer.measure(SHORT_WEEKDAYS[day], labelStyle)
                drawText(label, topLeft = Offset(0f, y + (cellHeight - label.size.height) / 2))
                row.forEachIndexed { hour, ms ->
                    val color =
                        if (ms == 0L) empty else accent.copy(alpha = HEAT_MIN_ALPHA + (1 - HEAT_MIN_ALPHA) * ms / max)
                    drawRoundRect(
                        color,
                        Offset(labelWidth + hour * cellWidth + gap / 2, y + gap / 2),
                        Size(cellWidth - gap, cellHeight - gap),
                        radius,
                    )
                }
            }
            (0 until Heatmap.HOURS step HOUR_LABEL_STEP).forEach { hour ->
                val layout = measurer.measure(hour.toString(), labelStyle)
                drawText(
                    layout,
                    topLeft = Offset(labelWidth + hour * cellWidth, Heatmap.DAYS * cellHeight + 2.dp.toPx()),
                )
            }
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.denseRowGap),
        ) {
            Text(stringResource(Res.string.heatmap_less), style = MaterialTheme.typography.labelSmall)
            listOf(0f, 0.35f, 0.7f, 1f).forEach { level ->
                Box(
                    Modifier
                        .size(12.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(if (level == 0f) empty else accent.copy(alpha = level)),
                )
            }
            Text(stringResource(Res.string.heatmap_more), style = MaterialTheme.typography.labelSmall)
        }
    }
}

/** A thin horizontal bar for shares and rates, in the colour of what it measures. */
@Composable
internal fun ShareBar(fraction: Float, color: Color, modifier: Modifier = Modifier) {
    Box(
        modifier
            .fillMaxWidth()
            .height(6.dp)
            .clip(RoundedCornerShape(3.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHigh),
    ) {
        if (fraction > 0f) {
            Box(
                Modifier
                    .fillMaxWidth(fraction.coerceIn(0f, 1f))
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(color),
            )
        }
    }
}
