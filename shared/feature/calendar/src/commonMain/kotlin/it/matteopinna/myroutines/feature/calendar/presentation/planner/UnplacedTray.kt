package it.matteopinna.myroutines.feature.calendar.presentation.planner

import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import it.matteopinna.myroutines.designsystem.component.LATE_MARK
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.calendar.presentation.GridDrop

/**
 * The tasks the plan has no room for, above the grid: held and dragged onto an hour they get that time.
 * Tapping a free hour of the grid does the same without dragging.
 */
@Composable
internal fun UnplacedTray(
    current: PlannerUiState,
    drop: GridDrop,
    onOpen: (String) -> Unit,
    onPlace: (taskId: String, minute: Int) -> Unit,
) {
    val unplaced = current.ranked.filter { (scored, block) -> block == null && !scored.candidate.forGoal }
    if (unplaced.isEmpty() || !current.canPlan) return
    // The row must not clip or scroll while a chip is being dragged down.
    var dragging by remember { mutableStateOf(false) }
    LazyRow(
        modifier = Modifier.zIndex(if (dragging) 1f else 0f),
        horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item),
        userScrollEnabled = !dragging,
    ) {
        items(unplaced, key = { it.first.candidate.id }) { (scored, _) ->
            val id = scored.candidate.id
            val late = current.late.any { it.id == id }
            val title = if (late) "$LATE_MARK ${scored.candidate.title}" else scored.candidate.title
            DraggableTask(id, title, drop, { dragging = it }, onOpen, onPlace)
        }
    }
}

@Composable
private fun DraggableTask(
    id: String,
    title: String,
    drop: GridDrop,
    onDragging: (Boolean) -> Unit,
    onOpen: (String) -> Unit,
    onPlace: (String, Int) -> Unit,
) {
    var origin by remember { mutableStateOf(Offset.Zero) }
    var offset by remember { mutableStateOf(Offset.Zero) }
    var finger by remember { mutableStateOf(Offset.Zero) }
    val haptics = LocalHapticFeedback.current
    val place by rememberUpdatedState(onPlace)
    val release = {
        offset = Offset.Zero
        onDragging(false)
    }
    AssistChip(
        onClick = { onOpen(id) },
        label = { Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        modifier =
            Modifier
                .widthIn(max = 220.dp)
                .onGloballyPositioned { if (offset == Offset.Zero) origin = it.positionInRoot() }
                .graphicsLayer {
                    translationX = offset.x
                    translationY = offset.y
                }.pointerInput(id) {
                    detectDragGesturesAfterLongPress(
                        onDragStart = { start ->
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            finger = origin + start
                            onDragging(true)
                        },
                        onDrag = { change, amount ->
                            change.consume()
                            offset += amount
                            finger += amount
                        },
                        onDragEnd = {
                            val minute = drop.minuteAt(finger)
                            release()
                            if (minute != null) place(id, minute)
                        },
                        onDragCancel = { release() },
                    )
                },
    )
}
