package it.matteopinna.myroutines.feature.tasks.presentation.tasks

import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.input.pointer.pointerInput
import it.matteopinna.myroutines.feature.tasks.domain.GroupKey
import it.matteopinna.myroutines.feature.tasks.domain.Task

/** Callbacks of the timeline: open a task, move the window, tell how many days fit. */
internal class TimelineActions(
    val onOpen: (String) -> Unit,
    val onShift: (Int) -> Unit,
    val onToday: () -> Unit,
    val onDays: (Int) -> Unit,
    val onMoveDates: (Task, Int) -> Unit,
    val onMove: (Task, GroupKey) -> Unit,
)

internal class TimelineLaneDrag {
    var pointer by mutableStateOf(Offset.Zero)
        private set
    var active by mutableStateOf(false)
        private set

    private var targets by mutableStateOf(emptyList<GroupKey>())
    private val regions = mutableStateMapOf<String, LaneRegion>()

    val hovered: GroupKey?
        get() =
            if (active) {
                targets.firstOrNull { target ->
                    regions.values.any { region -> region.group == target && region.bounds.contains(pointer) }
                }
            } else {
                null
            }

    fun register(
        id: String,
        group: GroupKey,
        bounds: Rect,
    ) {
        regions[id] = LaneRegion(group, bounds)
    }

    fun unregister(id: String) {
        regions.remove(id)
    }

    fun start(
        at: Offset,
        targets: List<GroupKey>,
    ) {
        pointer = at
        this.targets = targets
        active = true
    }

    fun moveBy(amount: Offset) {
        pointer += amount
    }

    fun end(): GroupKey? {
        val target = hovered
        active = false
        targets = emptyList()
        return target
    }

    private data class LaneRegion(
        val group: GroupKey,
        val bounds: Rect,
    )
}

/** Horizontal drag of a bar over the days, to move the task's dates. */
internal fun Modifier.dateDrag(
    key: String,
    dayPx: Float,
    onDrag: (Float) -> Unit,
    onEnd: () -> Unit,
    onCancel: () -> Unit,
): Modifier =
    pointerInput(key, dayPx) {
        detectHorizontalDragGestures(onDragEnd = onEnd, onDragCancel = onCancel) { change, amount ->
            change.consume()
            onDrag(amount)
        }
    }

/** Long-press drag of a bar to another lane; [origin] is where the bar is when the drag starts. */
internal fun Modifier.laneDrag(
    key: String,
    targets: List<GroupKey>,
    drag: TimelineLaneDrag,
    origin: () -> Offset,
    onMove: (GroupKey) -> Unit,
): Modifier =
    pointerInput(key, targets) {
        detectDragGesturesAfterLongPress(
            onDragStart = { offset -> drag.start(origin() + offset, targets) },
            onDragEnd = { drag.end()?.let(onMove) },
            onDragCancel = { drag.end() },
        ) { change, amount ->
            change.consume()
            drag.moveBy(amount)
        }
    }
