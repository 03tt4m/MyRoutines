package it.matteopinna.myroutines.designsystem.component

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector

/** What a swipe does. The row always springs back: the action changes data and the list redraws. */
data class SwipeAction(
    val icon: ImageVector,
    val color: Color,
    val onTrigger: () -> Unit,
)
