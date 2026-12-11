package it.matteopinna.myroutines.feature.calendar.presentation.planner

import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import it.matteopinna.myroutines.feature.calendar.resources.Res
import it.matteopinna.myroutines.feature.calendar.resources.planner_drag
import it.matteopinna.myroutines.feature.calendar.resources.planner_move_down
import it.matteopinna.myroutines.feature.calendar.resources.planner_move_up
import org.jetbrains.compose.resources.stringResource
import kotlin.math.abs

/** The priority being dragged and where each row on screen is. */
internal class PriorityDrag {
    var id by mutableStateOf<String?>(null)
        private set
    var offset by mutableFloatStateOf(0f)
        private set
    private val centres = mutableMapOf<String, Float>()

    fun place(row: String, centre: Float) {
        centres[row] = centre
    }

    fun forget(row: String) {
        centres.remove(row)
    }

    fun start(row: String) {
        id = row
        offset = 0f
    }

    fun move(by: Float) {
        offset += by
    }

    /** The row nearest to where the dragged one was let go; null when nothing was being dragged. */
    fun drop(): Pair<String, String>? {
        val dragged = id ?: return null
        val centre = centres[dragged]?.plus(offset)
        val target = centre?.let { at -> centres.minByOrNull { abs(it.value - at) }?.key }
        cancel()
        return target?.let { dragged to it }
    }

    fun cancel() {
        id = null
        offset = 0f
    }
}

/** Follows the finger while this row is the dragged one. */
@Composable
internal fun Modifier.draggedPriority(id: String, drag: PriorityDrag): Modifier {
    DisposableEffect(id) { onDispose { drag.forget(id) } }
    return zIndex(if (drag.id == id) 1f else 0f)
        // Measured before the shift below, so a row keeps its place while dragged.
        .onGloballyPositioned { drag.place(id, it.positionInRoot().y + it.size.height / 2f) }
        .graphicsLayer { translationY = if (drag.id == id) drag.offset else 0f }
}

/** The grip of a priority: drag it, or use the move actions of a screen reader. */
@Composable
internal fun PriorityHandle(id: String, drag: PriorityDrag, onDrop: (String, String) -> Unit, onStep: (Int) -> Unit) {
    val drop by rememberUpdatedState(onDrop)
    val label = stringResource(Res.string.planner_drag)
    val up = stringResource(Res.string.planner_move_up)
    val down = stringResource(Res.string.planner_move_down)
    Box(
        Modifier
            .size(width = 24.dp, height = 40.dp)
            .pointerHoverIcon(PointerIcon.Hand)
            .pointerInput(id) {
                detectDragGestures(
                    onDragStart = { drag.start(id) },
                    onDrag = { change, amount ->
                        change.consume()
                        drag.move(amount.y)
                    },
                    onDragEnd = { drag.drop()?.let { (from, to) -> drop(from, to) } },
                    onDragCancel = drag::cancel,
                )
            }.semantics {
                contentDescription = label
                customActions =
                    listOf(
                        CustomAccessibilityAction(up) {
                            onStep(-1)
                            true
                        },
                        CustomAccessibilityAction(down) {
                            onStep(1)
                            true
                        },
                    )
            },
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            Icons.Rounded.Menu,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.outline,
            modifier = Modifier.size(18.dp),
        )
    }
}
