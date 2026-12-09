package it.matteopinna.myroutines.feature.tasks.presentation.tasks

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import it.matteopinna.myroutines.core.time.shortDateLabel
import it.matteopinna.myroutines.designsystem.component.TextButton
import it.matteopinna.myroutines.feature.tasks.domain.TimelineWindow
import it.matteopinna.myroutines.feature.tasks.resources.Res
import it.matteopinna.myroutines.feature.tasks.resources.timeline_next
import it.matteopinna.myroutines.feature.tasks.resources.timeline_previous
import it.matteopinna.myroutines.feature.tasks.resources.timeline_range
import it.matteopinna.myroutines.feature.tasks.resources.timeline_today
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.stringResource

private val DAY_HEADER_HEIGHT = 40.dp

private val WEEKDAYS = listOf("lun", "mar", "mer", "gio", "ven", "sab", "dom")

@Composable
internal fun WindowNav(window: TimelineWindow, today: LocalDate, actions: TimelineActions) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = { actions.onShift(-1) }) {
            Icon(
                Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                contentDescription = stringResource(Res.string.timeline_previous),
            )
        }
        TextButton(onClick = actions.onToday, enabled = window.start != today) {
            Text(stringResource(Res.string.timeline_today))
        }
        IconButton(onClick = { actions.onShift(1) }) {
            Icon(
                Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = stringResource(Res.string.timeline_next),
            )
        }
        Text(
            text =
                stringResource(
                    Res.string.timeline_range,
                    shortDateLabel(window.start, today),
                    shortDateLabel(window.end, today),
                ),
            style = MaterialTheme.typography.titleSmall,
            modifier = Modifier.padding(start = 8.dp),
        )
    }
}

@Composable
internal fun DayHeader(window: TimelineWindow, today: LocalDate, dayWidth: Dp) {
    Row(Modifier.height(DAY_HEADER_HEIGHT), verticalAlignment = Alignment.CenterVertically) {
        window.dates.forEach { date ->
            val isToday = date == today
            Text(
                text = "${WEEKDAYS[date.dayOfWeek.ordinal]} ${date.day}",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (isToday) FontWeight.SemiBold else FontWeight.Normal,
                color = if (isToday) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                maxLines = 1,
                modifier = Modifier.width(dayWidth),
            )
        }
    }
}
