package it.matteopinna.myroutines.feature.calendar.presentation

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitLongPressOrCancellation
import androidx.compose.foundation.gestures.awaitTouchSlopOrCancellation
import androidx.compose.foundation.gestures.drag
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isAltPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.input.pointer.changedToUp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import it.matteopinna.myroutines.feature.calendar.resources.Res
import it.matteopinna.myroutines.feature.calendar.resources.move_day_after
import it.matteopinna.myroutines.feature.calendar.resources.move_day_before
import it.matteopinna.myroutines.feature.calendar.resources.move_earlier
import it.matteopinna.myroutines.feature.calendar.resources.move_later
import org.jetbrains.compose.resources.stringResource

private typealias OnMove = ((days: Int, minutes: Int) -> Unit)?

/** The size of the grid a drag is measured against. */
internal data class DragGrid(
    val hourPx: Float,
    val columnPx: Float,
    val columns: Int,
)

/** Where a dragged item currently is, relative to its place. */
internal class ItemDragState {
    var dragging by mutableStateOf(false)
    var offset by mutableStateOf(Offset.Zero)

    /** Where the item and the finger holding it are on screen, to scroll the grid at its edges. */
    var originY = 0f
    var pointerY = 0f
}

/** Moving an item by dragging it, by Alt and the arrows, or through accessibility actions. */
@Composable
internal fun Modifier.movable(
    itemKey: Any,
    grid: DragGrid,
    state: ItemDragState,
    onDragActive: (Boolean) -> Unit,
    onMove: State<OnMove>,
): Modifier {
    val actions = moveActions(grid.columns, onMove)
    val haptics = LocalHapticFeedback.current
    return onGloballyPositioned { if (!state.dragging) state.originY = it.positionInRoot().y }
        .pointerInput(itemKey, grid.hourPx, grid.columnPx, grid.columns) {
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false)
                // A mouse moves the item at once; a finger holds it first, so the grid still scrolls.
                val mouse = down.type == PointerType.Mouse
                val started =
                    if (mouse) {
                        awaitTouchSlopOrCancellation(down.id) { change, _ -> change.consume() }
                    } else {
                        awaitLongPressOrCancellation(down.id)
                    }
                if (started == null) return@awaitEachGesture
                // The finger hides the item: the vibration says it can now be moved.
                if (!mouse) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                // The distance covered before the drag was recognised counts too.
                state.offset = if (mouse) started.position - down.position else Offset.Zero
                state.pointerY = state.originY + started.position.y
                state.dragging = true
                onDragActive(true)
                var finished = false
                try {
                    finished =
                        drag(started.id) { change ->
                            val amount = change.positionChange()
                            change.consume()
                            state.offset += amount
                            state.pointerY += amount.y
                        }
                    // The release of a drag is not also a tap on the item.
                    if (finished) currentEvent.changes.forEach { if (it.changedToUp()) it.consume() }
                } finally {
                    val (days, minutes) =
                        dragToMove(state.offset.x, state.offset.y, grid.hourPx, grid.columnPx, grid.columns)
                    state.release(onDragActive)
                    if (finished) onMove.value?.invoke(days, minutes)
                }
            }
        }.onPreviewKeyEvent { moveByKey(it, onMove.value) }
        // Screen readers and switch users cannot drag: the same moves as actions.
        .semantics { customActions = actions }
}

private fun ItemDragState.release(onDragActive: (Boolean) -> Unit) {
    dragging = false
    offset = Offset.Zero
    onDragActive(false)
}

/** Alt + arrows: the keyboard way to move the item (15 minutes, one day). */
private fun moveByKey(
    event: KeyEvent,
    move: OnMove,
): Boolean {
    if (event.type != KeyEventType.KeyDown || !event.isAltPressed || move == null) return false
    val (days, minutes) =
        when (event.key) {
            Key.DirectionUp -> 0 to -DRAG_SNAP_MINUTES
            Key.DirectionDown -> 0 to DRAG_SNAP_MINUTES
            Key.DirectionLeft -> -1 to 0
            Key.DirectionRight -> 1 to 0
            else -> return false
        }
    move(days, minutes)
    return true
}

/** Earlier and later always; the day before and after only when there is more than one column. */
@Composable
private fun moveActions(
    columns: Int,
    onMove: State<OnMove>,
): List<CustomAccessibilityAction> {
    fun action(
        label: String,
        days: Int,
        minutes: Int,
    ) = CustomAccessibilityAction(label) {
        onMove.value?.invoke(days, minutes)
        true
    }
    val sameDay =
        listOf(
            action(stringResource(Res.string.move_earlier, DRAG_SNAP_MINUTES), 0, -DRAG_SNAP_MINUTES),
            action(stringResource(Res.string.move_later, DRAG_SNAP_MINUTES), 0, DRAG_SNAP_MINUTES),
        )
    val dayBefore = stringResource(Res.string.move_day_before)
    val dayAfter = stringResource(Res.string.move_day_after)
    return if (columns > 1) sameDay + action(dayBefore, -1, 0) + action(dayAfter, 1, 0) else sameDay
}
