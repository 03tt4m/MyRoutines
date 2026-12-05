package it.matteopinna.myroutines.feature.tasks.presentation.tasks

import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateMap
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import it.matteopinna.myroutines.feature.tasks.domain.GroupKey
import it.matteopinna.myroutines.feature.tasks.domain.Task

/** What a long press and drag of a card needs: the card in hand, where it is, and where the columns are. */
internal class BoardDrag {
    var task: Task? by mutableStateOf(null)
    var pointer: Offset by mutableStateOf(Offset.Zero)
    var boardBounds: Rect? = null
    val columns: SnapshotStateMap<String, Rect> = mutableStateMapOf()
    private var targets: List<GroupKey> = emptyList()

    /** The column under the pointer where the card in hand can go, if any. */
    val hovered: GroupKey?
        get() = targets.firstOrNull { columns[it.toString()]?.contains(pointer) == true }

    fun start(task: Task, at: Offset, targets: List<GroupKey>) {
        this.task = task
        this.targets = targets
        pointer = at
    }

    fun end(): Pair<Task, GroupKey>? {
        val held = task
        val target = hovered
        task = null
        targets = emptyList()
        return if (held != null && target != null) held to target else null
    }
}

internal val EDGE_SCROLL = 48.dp

internal const val EDGE_STEP = 24f

internal const val EDGE_TICK_MS = 16L

@Composable
internal fun DragChip(title: String, at: Offset) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        shadowElevation = 6.dp,
        modifier =
            Modifier
                .zIndex(1f)
                .width(COLUMN_WIDTH - 40.dp)
                .offset {
                    androidx.compose.ui.unit
                        .IntOffset(at.x.toInt(), at.y.toInt())
                },
    ) {
        Text(title, maxLines = 1, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(12.dp))
    }
}
