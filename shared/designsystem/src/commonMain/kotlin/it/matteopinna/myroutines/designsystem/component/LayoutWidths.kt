package it.matteopinna.myroutines.designsystem.component

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Widths of the page layouts from the style guide ("Schermo orizzontale prima di tutto"), in one place so
 * every screen switches at the same size: list and detail side by side from [wideFrom], one column below.
 */
object LayoutWidths {
    /** From this width (a tablet or a window) a page shows two panes; below it, one column. */
    val wideFrom: Dp = 840.dp

    /** The list pane of a list-and-detail page (the guide says up to 46% and at most 580 dp). */
    val listMax: Dp = 580.dp

    /** A single column of text and cards. */
    val contentMax: Dp = 720.dp

    /** The side pane of a two-column page (context, secondary sections). */
    val sideMax: Dp = 460.dp

    /** True when the page has room for two panes. */
    fun isWide(width: Dp): Boolean = width >= wideFrom
}
