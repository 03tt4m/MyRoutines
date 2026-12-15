package it.matteopinna.myroutines.feature.calendar.presentation

import kotlin.math.roundToInt

/** Minutes the drag snaps to. */
internal const val DRAG_SNAP_MINUTES = 15

private const val MINUTES_PER_HOUR = 60

/**
 * Converts a drag distance in pixels to a move: whole days across columns and minutes down the hour grid,
 * snapped to [DRAG_SNAP_MINUTES]. With a single column there are no days to cross.
 */
internal fun dragToMove(dxPx: Float, dyPx: Float, hourPx: Float, columnPx: Float, columns: Int): Pair<Int, Int> {
    val days = if (columns > 1 && columnPx > 0f) (dxPx / columnPx).roundToInt() else 0
    val rawMinutes = dyPx / hourPx * MINUTES_PER_HOUR
    val minutes = (rawMinutes / DRAG_SNAP_MINUTES).roundToInt() * DRAG_SNAP_MINUTES
    return days to minutes
}
