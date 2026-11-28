package it.matteopinna.myroutines.feature.tasks.presentation.tasks

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import it.matteopinna.myroutines.feature.tasks.domain.GroupKey
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class TimelineLaneDragTest {
    @Test
    fun dropsOnRegisteredTargetLane() {
        val target = GroupKey.ByProject("target")
        val drag = TimelineLaneDrag()
        drag.register("target-header", target, Rect(20f, 80f, 200f, 120f))
        drag.start(Offset(10f, 40f), listOf(target))
        drag.moveBy(Offset(20f, 50f))

        assertEquals(target, drag.hovered)
        assertEquals(target, drag.end())
        assertNull(drag.hovered)
    }

    @Test
    fun ignoresLanesThatAreNotMoveTargets() {
        val visible = GroupKey.ByProject("visible")
        val target = GroupKey.ByProject("target")
        val drag = TimelineLaneDrag()
        drag.register("visible-header", visible, Rect(20f, 80f, 200f, 120f))
        drag.start(Offset(10f, 40f), listOf(target))
        drag.moveBy(Offset(20f, 50f))

        assertNull(drag.hovered)
        assertNull(drag.end())
    }
}
