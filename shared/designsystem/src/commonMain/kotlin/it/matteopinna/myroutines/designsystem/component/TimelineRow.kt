package it.matteopinna.myroutines.designsystem.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

private val TIME_COLUMN_WIDTH = 56.dp

/** "07:05" for a minute of the day (0 to 1439). */
fun formatMinuteOfDay(minute: Int): String =
    (minute / MINUTES_PER_HOUR).toString().padStart(2, '0') + ":" +
        (minute % MINUTES_PER_HOUR).toString().padStart(2, '0')

private const val MINUTES_PER_HOUR = 60

/** A row of a day timeline: the time on the left in tabular figures, the entry on the right. */
@Composable
fun TimelineRow(
    time: String,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(AppTimelineGap),
            verticalAlignment = Alignment.Top,
        ) {
            Text(
                text = time,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.width(TIME_COLUMN_WIDTH).padding(top = 14.dp),
            )
            Row(Modifier.weight(1f)) { content() }
        }
    }
}

private val AppTimelineGap = 8.dp

/**
 * One entry of a day schedule. [minute] is the minute of the day; [allDay] entries come first and have no time;
 * entries with neither go last. The content is whatever the area that owns the entry wants to show.
 */
class TimelineSlot(
    val key: String,
    val minute: Int?,
    val allDay: Boolean = false,
    /** What the overview beside the schedule says about the entry; null for entries without one. */
    val summary: SlotSummary? = null,
    /** [onTap] selects the entry; entries without a [summary] may ignore it. */
    val content: @Composable (onTap: () -> Unit) -> Unit,
) {
    val sortKey: Int get() = if (allDay) -1 else minute ?: Int.MAX_VALUE
}

/** The relevant facts of a schedule entry, and how to open it where it lives. */
class SlotSummary(
    val title: String,
    val startMinute: Int?,
    val endMinute: Int?,
    val details: List<String>,
    val open: () -> Unit,
)
