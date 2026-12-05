package it.matteopinna.myroutines.feature.calendar.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isAltPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import it.matteopinna.myroutines.feature.calendar.domain.CalendarItem
import it.matteopinna.myroutines.feature.calendar.domain.ItemType
import it.matteopinna.myroutines.feature.calendar.domain.Presence
import it.matteopinna.myroutines.feature.calendar.resources.Res
import it.matteopinna.myroutines.feature.calendar.resources.move_day_after
import it.matteopinna.myroutines.feature.calendar.resources.move_day_before
import it.matteopinna.myroutines.feature.calendar.resources.move_earlier
import it.matteopinna.myroutines.feature.calendar.resources.move_later
import org.jetbrains.compose.resources.stringResource

private const val DRAG_ALPHA = 0.85f

@Composable
internal fun TimedItem(
    item: CalendarItem,
    onClick: (CalendarItem) -> Unit,
    onMove: ((days: Int, minutes: Int) -> Unit)?,
    onDragActive: (Boolean) -> Unit,
    hourPx: Float,
    columnPx: Float,
    columns: Int,
    modifier: Modifier,
) {
    val colors = item.colors()
    var dragging by remember { mutableStateOf(false) }
    var offset by remember { mutableStateOf(Offset.Zero) }
    val currentOnMove by rememberUpdatedState(onMove)
    val earlier = stringResource(Res.string.move_earlier, DRAG_SNAP_MINUTES)
    val later = stringResource(Res.string.move_later, DRAG_SNAP_MINUTES)
    val dayBefore = stringResource(Res.string.move_day_before)
    val dayAfter = stringResource(Res.string.move_day_after)
    Column(
        modifier
            .zIndex(if (dragging) 1f else 0f)
            .graphicsLayer {
                translationX = offset.x
                translationY = offset.y
                alpha = if (dragging) DRAG_ALPHA else 1f
            }.clip(MaterialTheme.shapes.extraSmall)
            .background(if (item.presence == Presence.ABSENT) colors.container.copy(alpha = 0.4f) else colors.container)
            .clickable { onClick(item) }
            .then(
                if (onMove == null) {
                    Modifier
                } else {
                    Modifier
                        .pointerInput(item.key, hourPx, columnPx, columns) {
                            detectDragGesturesAfterLongPress(
                                onDragStart = {
                                    dragging = true
                                    onDragActive(true)
                                },
                                onDrag = { change, amount ->
                                    change.consume()
                                    offset += amount
                                },
                                onDragEnd = {
                                    val (days, minutes) = dragToMove(offset.x, offset.y, hourPx, columnPx, columns)
                                    dragging = false
                                    offset = Offset.Zero
                                    onDragActive(false)
                                    currentOnMove?.invoke(days, minutes)
                                },
                                onDragCancel = {
                                    dragging = false
                                    offset = Offset.Zero
                                    onDragActive(false)
                                },
                            )
                        }.onPreviewKeyEvent { event ->
                            // Alt + arrows: the keyboard way to move the item (15 minutes, one day).
                            if (event.type != KeyEventType.KeyDown ||
                                !event.isAltPressed
                            ) {
                                return@onPreviewKeyEvent false
                            }
                            val move = currentOnMove ?: return@onPreviewKeyEvent false
                            when (event.key) {
                                Key.DirectionUp -> move(0, -DRAG_SNAP_MINUTES)
                                Key.DirectionDown -> move(0, DRAG_SNAP_MINUTES)
                                Key.DirectionLeft -> move(-1, 0)
                                Key.DirectionRight -> move(1, 0)
                                else -> return@onPreviewKeyEvent false
                            }
                            true
                        }.semantics {
                            // Screen readers and switch users cannot drag: the same moves as actions.
                            customActions =
                                buildList {
                                    add(
                                        CustomAccessibilityAction(earlier) {
                                            currentOnMove?.invoke(0, -DRAG_SNAP_MINUTES)
                                            true
                                        },
                                    )
                                    add(
                                        CustomAccessibilityAction(later) {
                                            currentOnMove?.invoke(0, DRAG_SNAP_MINUTES)
                                            true
                                        },
                                    )
                                    if (columns > 1) {
                                        add(
                                            CustomAccessibilityAction(dayBefore) {
                                                currentOnMove?.invoke(-1, 0)
                                                true
                                            },
                                        )
                                        add(
                                            CustomAccessibilityAction(dayAfter) {
                                                currentOnMove?.invoke(1, 0)
                                                true
                                            },
                                        )
                                    }
                                }
                        }
                },
            ).padding(horizontal = 4.dp, vertical = 2.dp),
    ) {
        Text(
            item.title,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Medium,
            color = colors.content,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            textDecoration = if (item.struckThrough) TextDecoration.LineThrough else null,
        )
        if (item.presence == Presence.ABSENT) {
            Text(
                text = "Non presente",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Text(
            timeRange(item.start, item.end),
            style = MaterialTheme.typography.labelSmall,
            color = colors.content,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** Done tasks and routines are struck through; actual activity is always "done" and stays readable. */
internal val CalendarItem.struckThrough: Boolean get() = done && type != ItemType.ACTIVITY
