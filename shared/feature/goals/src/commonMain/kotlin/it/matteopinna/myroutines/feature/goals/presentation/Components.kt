package it.matteopinna.myroutines.feature.goals.presentation

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.materialIcon
import androidx.compose.material.icons.materialPath
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import it.matteopinna.myroutines.designsystem.component.DatePickDialog
import it.matteopinna.myroutines.designsystem.component.TextButton
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.goals.domain.DailyValue
import it.matteopinna.myroutines.feature.goals.domain.Levels
import it.matteopinna.myroutines.feature.goals.resources.Res
import it.matteopinna.myroutines.feature.goals.resources.choose_date
import it.matteopinna.myroutines.feature.goals.resources.clear
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.stringResource

/** Material Rounded "flag", which the core icon set lacks. */
val GoalsIcon: ImageVector by lazy {
    materialIcon(name = "Rounded.Flag") {
        materialPath {
            moveTo(14.4f, 6.0f)
            lineToRelative(-0.24f, -1.2f)
            curveTo(14.07f, 4.34f, 13.66f, 4.0f, 13.18f, 4.0f)
            horizontalLineTo(6.0f)
            curveTo(5.45f, 4.0f, 5.0f, 4.45f, 5.0f, 5.0f)
            verticalLineToRelative(15.0f)
            curveToRelative(0.0f, 0.55f, 0.45f, 1.0f, 1.0f, 1.0f)
            reflectiveCurveToRelative(1.0f, -0.45f, 1.0f, -1.0f)
            verticalLineToRelative(-6.0f)
            horizontalLineToRelative(5.6f)
            lineToRelative(0.24f, 1.2f)
            curveToRelative(0.09f, 0.47f, 0.5f, 0.8f, 0.98f, 0.8f)
            horizontalLineTo(19.0f)
            curveToRelative(0.55f, 0.0f, 1.0f, -0.45f, 1.0f, -1.0f)
            verticalLineTo(7.0f)
            curveToRelative(0.0f, -0.55f, -0.45f, -1.0f, -1.0f, -1.0f)
            horizontalLineToRelative(-4.6f)
            close()
        }
    }
}

/**
 * Progress against the levels: the bar runs to the ideal (or the target), with a notch at the minimum
 * and at the target, so the three levels read at a glance.
 */
@Composable
fun LevelsBar(
    levels: Levels,
    value: Double,
    color: Color,
    modifier: Modifier = Modifier,
) {
    val track = MaterialTheme.colorScheme.surfaceContainerHighest
    val notch = MaterialTheme.colorScheme.onSurfaceVariant
    Canvas(modifier.fillMaxWidth().height(10.dp)) {
        val scale = maxOf(levels.bonus ?: levels.ideal ?: levels.target, levels.target)
        val radius = CornerRadius(size.height / 2, size.height / 2)
        drawRoundRect(track, cornerRadius = radius)
        val fill = (value / scale).coerceIn(0.0, 1.0).toFloat()
        if (fill > 0f) drawRoundRect(color, size = Size(size.width * fill, size.height), cornerRadius = radius)
        val marks =
            listOfNotNull(
                levels.minimum?.takeIf { it > 0 },
                levels.target.takeIf { levels.ideal != null || levels.bonus != null },
                levels.ideal?.takeIf { levels.bonus != null },
                levels.maximum?.takeIf { it < scale },
            )
        marks.forEach { mark ->
            val x = (mark / scale).toFloat().coerceIn(0f, 1f) * size.width
            drawLine(notch, Offset(x, -2f), Offset(x, size.height + 2f), strokeWidth = 2.dp.toPx())
        }
    }
}

/** One bar per day; the line is the daily share of the target when the window has an end. */
@Composable
fun TrendChart(
    days: List<DailyValue>,
    dailyTarget: Double?,
    color: Color,
    modifier: Modifier = Modifier,
) {
    val baseline = MaterialTheme.colorScheme.outlineVariant
    val guide = MaterialTheme.colorScheme.onSurfaceVariant
    Canvas(modifier.fillMaxWidth().height(96.dp)) {
        if (days.isEmpty()) return@Canvas
        val top = maxOf(days.maxOf { it.value }, dailyTarget ?: 0.0, 1e-9)
        val slot = size.width / days.size
        val barWidth = (slot * 0.7f).coerceAtMost(24.dp.toPx())
        days.forEachIndexed { index, day ->
            val height = (day.value.coerceAtLeast(0.0) / top).toFloat() * size.height
            if (height > 0f) {
                drawRoundRect(
                    color,
                    topLeft = Offset(index * slot + (slot - barWidth) / 2, size.height - height),
                    size = Size(barWidth, height),
                    cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx()),
                )
            }
        }
        drawLine(baseline, Offset(0f, size.height), Offset(size.width, size.height), strokeWidth = 1.dp.toPx())
        if (dailyTarget != null && dailyTarget > 0) {
            val y = size.height - (dailyTarget / top).toFloat() * size.height
            drawLine(guide, Offset(0f, y), Offset(size.width, y), strokeWidth = 1.dp.toPx())
        }
    }
}

/** A small coloured pill with a short status. */
@Composable
fun Badge(text: String, color: Color, modifier: Modifier = Modifier) {
    Text(
        text,
        style = MaterialTheme.typography.labelMedium,
        color = color,
        modifier =
            modifier
                .clip(MaterialTheme.shapes.small)
                .background(color.copy(alpha = 0.14f))
                .padding(horizontal = 8.dp, vertical = 3.dp),
    )
}

/** A labelled day with "Scegli" and, when [clearable], "Togli". */
@Composable
fun DateField(
    label: String,
    date: LocalDate?,
    today: LocalDate,
    noneLabel: String,
    onChange: (LocalDate?) -> Unit,
    clearable: Boolean = true,
) {
    var picking by remember { mutableStateOf(false) }
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.weight(1f)) {
            Text(
                label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(date?.let { dateLabel(it, today) } ?: noneLabel, style = MaterialTheme.typography.bodyLarge)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.tight)) {
            if (clearable &&
                date != null
            ) {
                TextButton(onClick = { onChange(null) }) { Text(stringResource(Res.string.clear)) }
            }
            TextButton(onClick = { picking = true }) { Text(stringResource(Res.string.choose_date)) }
        }
    }
    if (picking) {
        DatePickDialog(
            initial = date ?: today,
            onDismiss = { picking = false },
            onConfirm = {
                picking = false
                onChange(it)
            },
        )
    }
}
