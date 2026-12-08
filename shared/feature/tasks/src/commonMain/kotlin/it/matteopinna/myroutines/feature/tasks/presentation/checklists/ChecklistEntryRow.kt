package it.matteopinna.myroutines.feature.tasks.presentation.checklists

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import it.matteopinna.myroutines.core.checklist.ChecklistPlace
import it.matteopinna.myroutines.core.checklist.ChecklistTree
import it.matteopinna.myroutines.feature.tasks.resources.Res
import it.matteopinna.myroutines.feature.tasks.resources.checklist_add_sub
import it.matteopinna.myroutines.feature.tasks.resources.checklist_drag
import it.matteopinna.myroutines.feature.tasks.resources.checklist_indent
import it.matteopinna.myroutines.feature.tasks.resources.checklist_more
import it.matteopinna.myroutines.feature.tasks.resources.checklist_move_to_section
import it.matteopinna.myroutines.feature.tasks.resources.checklist_outdent
import it.matteopinna.myroutines.feature.tasks.resources.checklist_rename
import it.matteopinna.myroutines.feature.tasks.resources.editor_move_down
import it.matteopinna.myroutines.feature.tasks.resources.editor_move_up
import it.matteopinna.myroutines.feature.tasks.resources.editor_remove
import org.jetbrains.compose.resources.stringResource

private const val MAX_INDENT = 4
private val INDENT = 24.dp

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
internal fun ChecklistEntryRow(
    entry: ChecklistEntry,
    depth: Int,
    tree: ChecklistTree,
    events: ChecklistEvents,
    drag: ChecklistDrag,
    onAddUnder: () -> Unit,
    onMoveToSection: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val id = entry.place.id
    val colors = MaterialTheme.colorScheme
    val dragged = drag.draggedId == id
    var renaming by remember { mutableStateOf(false) }

    Row(
        modifier
            .fillMaxWidth()
            .zIndex(if (dragged) 1f else 0f)
            .graphicsLayer { translationY = if (dragged) drag.offset else 0f }
            .background(if (drag.targetId() == id) colors.secondaryContainer else Color.Transparent)
            .padding(start = INDENT * depth.coerceAtMost(MAX_INDENT)),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        DragHandle(id, tree, drag, events)
        Checkbox(checked = entry.done, onCheckedChange = { events.onToggle(id, it) })
        Text(
            text = entry.title,
            style = MaterialTheme.typography.bodyLarge,
            textDecoration = if (entry.done) TextDecoration.LineThrough else null,
            color = if (entry.done) colors.onSurfaceVariant else colors.onSurface,
            modifier = Modifier.weight(1f),
        )
        EntryMenu(id, tree, events, onAddUnder, { renaming = true }, onMoveToSection)
    }
    if (renaming) {
        ChecklistNameDialog(
            title = stringResource(Res.string.checklist_rename),
            initial = entry.title,
            suggestions = emptyList(),
            onDismiss = { renaming = false },
        ) {
            renaming = false
            events.onRename(id, it)
        }
    }
}

@Composable
private fun DragHandle(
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

@Composable
private fun EntryMenu(
    id: String,
    tree: ChecklistTree,
    events: ChecklistEvents,
    onAddUnder: () -> Unit,
    onRename: () -> Unit,
    onMoveToSection: () -> Unit,
) {
    var open by remember { mutableStateOf(false) }
    val close = { action: () -> Unit ->
        open = false
        action()
    }
    Box {
        IconButton(onClick = { open = true }) {
            Icon(Icons.Rounded.MoreVert, contentDescription = stringResource(Res.string.checklist_more))
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            MenuEntry(stringResource(Res.string.checklist_add_sub)) { close(onAddUnder) }
            MenuEntry(stringResource(Res.string.checklist_rename)) { close(onRename) }
            val moves: List<Pair<String, List<ChecklistPlace>?>> =
                listOf(
                    stringResource(Res.string.checklist_indent) to tree.indent(id),
                    stringResource(Res.string.checklist_outdent) to tree.outdent(id),
                    stringResource(Res.string.editor_move_up) to tree.shift(id, -1),
                    stringResource(Res.string.editor_move_down) to tree.shift(id, 1),
                )
            moves.forEach { (label, places) ->
                MenuEntry(label, enabled = places != null) { close { places?.let(events.onArrange) } }
            }
            MenuEntry(stringResource(Res.string.checklist_move_to_section)) { close(onMoveToSection) }
            MenuEntry(stringResource(Res.string.editor_remove)) { close { events.onDelete(id) } }
        }
    }
}

@Composable
private fun MenuEntry(
    label: String,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    DropdownMenuItem(text = { Text(label) }, enabled = enabled, onClick = onClick)
}
