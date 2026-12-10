package it.matteopinna.myroutines.feature.calendar.presentation.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

/** A colour to touch; [chosen] draws a ring around it. */
@Composable
internal fun ColorDot(color: Int, onClick: () -> Unit, chosen: Boolean = false) {
    val code = colorCode(color)
    Box(
        Modifier
            .size(40.dp)
            .clip(CircleShape)
            .border(2.dp, if (chosen) MaterialTheme.colorScheme.onSurface else Color.Transparent, CircleShape)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = code },
        contentAlignment = Alignment.Center,
    ) {
        Box(Modifier.size(28.dp).clip(CircleShape).background(Color(color)))
    }
}
