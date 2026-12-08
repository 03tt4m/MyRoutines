package it.matteopinna.myroutines.feature.tasks.presentation.checklists

import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import it.matteopinna.myroutines.core.checklist.ChecklistTree
import it.matteopinna.myroutines.feature.tasks.resources.Res
import it.matteopinna.myroutines.feature.tasks.resources.checklist_drag
import org.jetbrains.compose.resources.stringResource

/** What is being dragged and where the rows are, shared by the rows of one checklist. */
internal class ChecklistDrag(
    /** Entry id to top and height inside the list. */
    val bounds: MutableMap<String, Pair<Float, Int>>,
) {
    var draggedId by mutableStateOf<String?>(null)
    var offset by mutableFloatStateOf(0f)

    /** The row under the middle of the dragged one. */
    fun targetId(): String? {
        val id = draggedId ?: return null
        val (top, height) = bounds[id] ?: return null
        val middle = top + height / 2 + offset
        return bounds.entries
            .firstOrNull { (other, box) -> other != id && middle in box.first..(box.first + box.second) }
            ?.key
    }

    fun end() {
        draggedId = null
        offset = 0f
    }
}

@Composable
internal fun DragHandle(
    id: String,
    tree: ChecklistTree,
    drag: ChecklistDrag,
    events: ChecklistEvents,
) {
    val currentTree by rememberUpdatedState(tree)
    val currentEvents by rememberUpdatedState(events)
    Box(
        Modifier.size(40.dp).pointerInput(id) {
            detectDragGestures(
                onDragStart = { drag.draggedId = id },
                onDragEnd = {
                    val target = drag.targetId()
                    drag.end()
                    target?.let { currentTree.drop(id, it) }?.let(currentEvents.onArrange)
                },
                onDragCancel = drag::end,
            ) { change, amount ->
                change.consume()
                drag.offset += amount.y
            }
        },
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            Icons.Rounded.Menu,
            contentDescription = stringResource(Res.string.checklist_drag),
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
