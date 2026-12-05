package it.matteopinna.myroutines.feature.tasks.presentation.tasks

import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import it.matteopinna.myroutines.designsystem.theme.AppTheme

internal val COLUMN_WIDTH = 300.dp

/**
 * Kanban board (spec §3 Views): one column per group, scrolled sideways. In a grouping by priority,
 * project or state each card has "Sposta in", which changes that one field.
 */
@Composable
internal fun TaskBoard(
    state: TasksUiState,
    selectedId: String?,
    actions: BoardActions,
    modifier: Modifier = Modifier,
) {
    val spacing = AppTheme.spacing
    val drag = remember { BoardDrag() }
    // A plain scrolling row, so the column a card is dragged from stays composed while the board scrolls.
    val scroll = rememberScrollState()
    val edge = with(LocalDensity.current) { EDGE_SCROLL.toPx() }
    // While a card is held near the left or right edge, the columns scroll that way.
    LaunchedEffect(drag.task != null) {
        while (drag.task != null) {
            val bounds = drag.boardBounds
            val x = drag.pointer.x
            when {
                bounds != null && x < bounds.left + edge -> scroll.scrollBy(-EDGE_STEP)
                bounds != null && x > bounds.right - edge -> scroll.scrollBy(EDGE_STEP)
            }
            kotlinx.coroutines.delay(EDGE_TICK_MS)
        }
    }
    Box(modifier.onGloballyPositioned { drag.boardBounds = it.boundsInRoot() }) {
        Row(
            modifier =
                Modifier
                    .fillMaxHeight()
                    .horizontalScroll(scroll)
                    .padding(start = spacing.pageHorizontal, end = spacing.pageHorizontal, bottom = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(spacing.cardGap),
        ) {
            state.groups.forEach { group ->
                BoardColumn(group, state, selectedId, actions, drag)
            }
        }
        val dragged = drag.task
        val bounds = drag.boardBounds
        if (dragged != null && bounds != null) {
            DragChip(dragged.title, drag.pointer - bounds.topLeft)
        }
    }
}
