package it.matteopinna.myroutines.feature.calendar.presentation

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.designsystem.theme.labelColor
import it.matteopinna.myroutines.feature.calendar.domain.CalendarItem
import it.matteopinna.myroutines.feature.calendar.domain.ItemType

/** Each kind of item keeps its own look, so an event, a deadline and what was actually done never get confused. */
@Composable
internal fun CalendarItem.colors(): ItemColors {
    val scheme = MaterialTheme.colorScheme
    val semantic = AppTheme.semanticColors
    val base =
        when (type) {
            ItemType.EVENT -> {
                val color = labelColor(color ?: 0)
                ItemColors(color, if (color.luminance() > 0.5f) Color.Black else Color.White)
            }

            ItemType.BLOCK -> {
                ItemColors(scheme.primaryContainer, scheme.onPrimaryContainer)
            }

            ItemType.BUFFER, ItemType.TRAVEL -> {
                ItemColors(scheme.surfaceContainerHighest, scheme.onSurfaceVariant)
            }

            ItemType.DEADLINE -> {
                val tone = if (hardDeadline) semantic.negative else semantic.warning
                ItemColors(tone.copy(alpha = 0.2f), scheme.onSurface)
            }

            ItemType.PLANNED_TASK -> {
                ItemColors(scheme.secondaryContainer, scheme.onSecondaryContainer)
            }

            ItemType.ROUTINE -> {
                ItemColors(scheme.tertiaryContainer, scheme.onTertiaryContainer)
            }

            ItemType.ACTIVITY -> {
                ItemColors(semantic.positive.copy(alpha = 0.22f), scheme.onSurface)
            }

            ItemType.GOOGLE -> {
                val color = googleColor()
                ItemColors(color, if (color.luminance() > 0.5f) Color.Black else Color.White)
            }

            ItemType.GOOGLE_FREE -> {
                // Free time stays readable but light: it does not take time away from anything.
                ItemColors(googleColor().copy(alpha = 0.25f), scheme.onSurface)
            }
        }
    return if (done && type != ItemType.ACTIVITY) {
        base.copy(
            container = base.container.copy(alpha = base.container.alpha * 0.5f),
            content = base.content.copy(alpha = 0.7f),
        )
    } else {
        base
    }
}

/** The colour that marks the item in lists and month cells. */
@Composable
internal fun CalendarItem.markColor(): Color =
    when (type) {
        ItemType.EVENT -> labelColor(color ?: 0)
        ItemType.DEADLINE -> if (hardDeadline) AppTheme.semanticColors.negative else AppTheme.semanticColors.warning
        ItemType.ACTIVITY -> AppTheme.semanticColors.positive
        ItemType.BLOCK -> MaterialTheme.colorScheme.primary
        ItemType.ROUTINE -> MaterialTheme.colorScheme.tertiary
        ItemType.PLANNED_TASK -> MaterialTheme.colorScheme.secondary
        ItemType.BUFFER, ItemType.TRAVEL -> MaterialTheme.colorScheme.outline
        ItemType.GOOGLE, ItemType.GOOGLE_FREE -> googleColor()
    }

/** Google calendars bring their own colour (ARGB); without one they take the theme's primary. */
@Composable
private fun CalendarItem.googleColor(): Color {
    val argb = color ?: 0
    return if (argb == 0) MaterialTheme.colorScheme.primary else Color(argb)
}
