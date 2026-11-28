package it.matteopinna.myroutines.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import it.matteopinna.myroutines.designsystem.theme.contentColor

/** What a swipe does. The row always springs back: the action changes data and the list redraws. */
data class SwipeAction(
    val icon: ImageVector,
    val color: Color,
    val onTrigger: () -> Unit,
)

/**
 * A row with an action behind each side (start-to-end and end-to-start), for touch screens.
 * Anything done by swiping must also exist as a visible control or a semantics action.
 */
@Composable
fun SwipeActionRow(
    modifier: Modifier = Modifier,
    start: SwipeAction? = null,
    end: SwipeAction? = null,
    enabled: Boolean = true,
    content: @Composable () -> Unit,
) {
    val currentStart by rememberUpdatedState(start)
    val currentEnd by rememberUpdatedState(end)
    val state = rememberSwipeToDismissBoxState()
    // The box snaps back after the action: no confirmValueChange (deprecated), the anchors are
    // driven by the enable flags and the state is reset once the action has fired.
    LaunchedEffect(state.currentValue) {
        when (state.currentValue) {
            SwipeToDismissBoxValue.StartToEnd -> {
                currentStart?.onTrigger?.invoke()
                state.snapTo(SwipeToDismissBoxValue.Settled)
            }

            SwipeToDismissBoxValue.EndToStart -> {
                currentEnd?.onTrigger?.invoke()
                state.snapTo(SwipeToDismissBoxValue.Settled)
            }

            SwipeToDismissBoxValue.Settled -> {
                Unit
            }
        }
    }
    SwipeToDismissBox(
        state = state,
        modifier = modifier,
        enableDismissFromStartToEnd = enabled && start != null,
        enableDismissFromEndToStart = enabled && end != null,
        backgroundContent = {
            val action =
                when (state.dismissDirection) {
                    SwipeToDismissBoxValue.StartToEnd -> start
                    SwipeToDismissBoxValue.EndToStart -> end
                    SwipeToDismissBoxValue.Settled -> null
                }
            if (action != null) {
                Row(
                    Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(14.dp))
                        .background(action.color)
                        .padding(horizontal = 20.dp),
                    horizontalArrangement =
                        if (state.dismissDirection == SwipeToDismissBoxValue.StartToEnd) {
                            Arrangement.Start
                        } else {
                            Arrangement.End
                        },
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(action.icon, contentDescription = null, tint = action.color.contentColor())
                }
            }
        },
        content = { content() },
    )
}
