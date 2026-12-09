package it.matteopinna.myroutines.feature.calendar.presentation

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import it.matteopinna.myroutines.feature.calendar.domain.CalendarItem

private val BAR_WIDTH = 4.dp
private val GAP_WIDTH = 1.dp

/**
 * The thin bar with the colour of the calendar on the left edge, as on Google Calendar; a hairline keeps it apart
 * when the event has the same colour. Goes after the background and before the padding.
 */
@Composable
internal fun Modifier.calendarBar(item: CalendarItem): Modifier {
    val argb = item.calendarColor?.takeIf { it != 0 } ?: return this
    val bar = Color(argb)
    val gap = MaterialTheme.colorScheme.surface
    return drawWithContent {
        drawContent()
        drawRect(bar, size = Size(BAR_WIDTH.toPx(), size.height))
        drawRect(gap, Offset(BAR_WIDTH.toPx(), 0f), Size(GAP_WIDTH.toPx(), size.height))
    }
}

/** Left padding that leaves the room for [calendarBar]. */
internal val CalendarItem.barPadding get() = if (calendarColor != null) BAR_WIDTH + GAP_WIDTH else 0.dp
