package it.matteopinna.myroutines.feature.calendar.presentation

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

private val EDGE = 56.dp
private const val STEP = 18f
private const val TICK_MS = 16L

/** While an item is held near the top or bottom of the grid, the hours scroll and the item stays under the finger. */
internal class GridAutoScroll {
    var held: ItemDragState? by mutableStateOf(null)
    var viewport: Rect? = null

    @Composable
    fun Follow(scroll: ScrollState) {
        val edge = with(LocalDensity.current) { EDGE.toPx() }
        LaunchedEffect(held) {
            val item = held ?: return@LaunchedEffect
            while (true) {
                val bounds = viewport
                if (bounds != null) {
                    val step = edgeStep(item.pointerY, bounds.top, bounds.bottom, edge)
                    if (step != 0f) item.offset += Offset(0f, scroll.scrollBy(step))
                }
                delay(TICK_MS)
            }
        }
    }
}

/** How far to scroll for a pointer at [y]: back near the top, forward near the bottom, nothing in between. */
internal fun edgeStep(y: Float, top: Float, bottom: Float, edge: Float): Float =
    when {
        y < top + edge -> -STEP
        y > bottom - edge -> STEP
        else -> 0f
    }

internal val LocalGridAutoScroll = staticCompositionLocalOf<GridAutoScroll?> { null }
