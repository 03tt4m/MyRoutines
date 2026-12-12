package it.matteopinna.myroutines.feature.calendar.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.type
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import it.matteopinna.myroutines.feature.calendar.domain.CalendarItem
import it.matteopinna.myroutines.feature.calendar.domain.ItemType
import it.matteopinna.myroutines.feature.calendar.domain.Presence
import it.matteopinna.myroutines.feature.calendar.resources.Res
import it.matteopinna.myroutines.feature.calendar.resources.event_presence_absent
import org.jetbrains.compose.resources.stringResource

private const val DRAG_ALPHA = 0.85f

@Composable
internal fun TimedItem(
    item: CalendarItem,
    onClick: (CalendarItem) -> Unit,
    onMove: ((days: Int, minutes: Int) -> Unit)?,
    onDragActive: (Boolean) -> Unit,
    onResize: ((minutes: Int) -> Unit)?,
    hourPx: Float,
    columnPx: Float,
    columns: Int,
    modifier: Modifier,
) {
    val colors = item.colors()
    val drag = remember { ItemDragState() }
    val currentOnMove = rememberUpdatedState(onMove)
    val currentOnResize = rememberUpdatedState(onResize)
    val resize = remember { ResizeState() }
    val autoScroll = LocalGridAutoScroll.current
    val onHeld: (Boolean) -> Unit = { active ->
        autoScroll?.held = drag.takeIf { active }
        onDragActive(active)
    }
    // An item removed while held (by a sync, for example) must not leave the grid scrolling.
    DisposableEffect(drag) { onDispose { if (autoScroll?.held == drag) autoScroll.held = null } }
    val movable =
        if (onMove == null) {
            Modifier
        } else {
            Modifier.movable(item.key, DragGrid(hourPx, columnPx, columns), drag, onHeld, currentOnMove)
        }
    Box(
        modifier
            .zIndex(if (drag.dragging || resize.active) 1f else 0f)
            .stretchBottom(resize)
            .graphicsLayer {
                translationX = drag.offset.x
                translationY = drag.offset.y
                alpha = if (drag.dragging) DRAG_ALPHA else 1f
            }.clip(MaterialTheme.shapes.extraSmall)
            .background(if (item.presence == Presence.ABSENT) colors.container.copy(alpha = 0.4f) else colors.container)
            .clickable(role = Role.Button) { onClick(item) }
            .then(movable)
            .resizeByEdge(hourPx, resize, currentOnResize)
            .calendarBar(item),
    ) {
        ItemText(item, colors)
        if (onResize != null) ResizeHandle()
    }
}

@Composable
private fun ItemText(item: CalendarItem, colors: ItemColors) {
    BoxWithConstraints {
        val room = maxWidth >= CHECK_FROM
        val compact = maxHeight < 34.dp
        Row(Modifier.padding(start = 4.dp + item.barPadding, end = 4.dp, top = 2.dp, bottom = 2.dp)) {
            if (room) TaskCheckBox(item.checkTaskId, item.done, color = colors.content, touch = 18.dp)
            ItemLines(item, colors, compact)
        }
    }
}

@Composable
private fun ItemLines(item: CalendarItem, colors: ItemColors, compact: Boolean) {
    Column {
        CalendarTitleText(
            item.displayTitle(),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Medium,
            color = colors.content,
            maxLines = if (compact) 1 else 2,
            overflow = TextOverflow.Ellipsis,
            textDecoration = if (item.isStruck()) TextDecoration.LineThrough else null,
        )
        if (item.presence == Presence.ABSENT) {
            Text(
                text = stringResource(Res.string.event_presence_absent),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (!compact) {
            Text(
                timeRange(item.start, item.end),
                style = MaterialTheme.typography.labelSmall,
                color = colors.content,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** Done tasks and routines are struck through; actual activity is always "done" and stays readable. */
internal val CalendarItem.struckThrough: Boolean get() = done && type != ItemType.ACTIVITY
