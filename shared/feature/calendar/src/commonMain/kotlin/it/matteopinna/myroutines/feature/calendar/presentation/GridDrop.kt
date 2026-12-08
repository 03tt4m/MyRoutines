package it.matteopinna.myroutines.feature.calendar.presentation

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.positionInRoot

private const val MINUTES_PER_HOUR = 60
private const val LAST_MINUTE = 24 * MINUTES_PER_HOUR - DRAG_SNAP_MINUTES
private const val STRIPE_STEP = 24f

/** Turns a point of the screen into a time of the grid, for what is dragged onto it from outside. */
internal class GridDrop {
    var viewport: Rect = Rect.Zero
    private var column: LayoutCoordinates? = null
    private var hourPx = 0f

    fun column(coordinates: LayoutCoordinates, hourPx: Float) {
        column = coordinates
        this.hourPx = hourPx
    }

    /** The quarter of an hour under [point] (in root coordinates); null outside the visible grid. */
    fun minuteAt(point: Offset): Int? {
        val coordinates = column?.takeIf { it.isAttached } ?: return null
        if (!viewport.contains(point) || hourPx <= 0f) return null
        val minutes = ((point.y - coordinates.positionInRoot().y) / hourPx * MINUTES_PER_HOUR).toInt()
        return (minutes / DRAG_SNAP_MINUTES * DRAG_SNAP_MINUTES).coerceIn(0, LAST_MINUTE)
    }
}

/** Oblique lines over the times kept free (lunch, night). */
internal fun DrawScope.drawBlocked(blocked: List<IntRange>, hourPx: Float, color: Color) {
    blocked.forEach { range ->
        val top = range.first * hourPx / MINUTES_PER_HOUR
        val bottom = range.last * hourPx / MINUTES_PER_HOUR
        clipRect(top = top, bottom = bottom) {
            drawRect(color.copy(alpha = 0.25f), Offset(0f, top), size.copy(height = bottom - top))
            var x = -(bottom - top)
            while (x < size.width) {
                drawLine(color, Offset(x, bottom), Offset(x + bottom - top, top), strokeWidth = 2f)
                x += STRIPE_STEP
            }
        }
    }
}
