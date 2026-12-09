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
                solid(labelColor(color ?: 0))
            }

            ItemType.BLOCK -> {
                blockColors(proposed)
            }

            ItemType.RESERVED -> {
                ItemColors(scheme.surfaceContainerHigh, scheme.onSurfaceVariant)
            }

            ItemType.BUFFER, ItemType.TRAVEL -> {
                ItemColors(scheme.surfaceContainerHighest, scheme.onSurfaceVariant)
            }

            ItemType.DEADLINE -> {
                deadlineColors(hardDeadline)
            }

            ItemType.PLANNED_TASK -> {
                confirmedColors(color ?: 0)
            }

            ItemType.ROUTINE -> {
                ItemColors(scheme.tertiaryContainer, scheme.onTertiaryContainer)
            }

            ItemType.ACTIVITY -> {
                ItemColors(semantic.positive.copy(alpha = 0.22f), scheme.onSurface)
            }

            ItemType.GOOGLE -> {
                solid(googleColor())
            }

            // Free time stays readable but light: it does not take time away from anything.
            ItemType.GOOGLE_FREE -> {
                ItemColors(googleColor().copy(alpha = 0.25f), scheme.onSurface)
            }
        }
    return if (done && type != ItemType.ACTIVITY) base.faded() else base
}

/** Light, see-through blue: what is only suggested. */
private val PROPOSED_FILL = Color(0x5964B5F6)

private const val LIGHT_FILL = 0.5f
private const val DONE_FILL = 0.5f
private const val DONE_TEXT = 0.7f

/** A filled item, with black or white text depending on how light the fill is. */
private fun solid(color: Color) = ItemColors(color, if (color.luminance() > LIGHT_FILL) Color.Black else Color.White)

@Composable
private fun deadlineColors(hard: Boolean): ItemColors {
    val tone = if (hard) AppTheme.semanticColors.negative else AppTheme.semanticColors.warning
    return ItemColors(tone.copy(alpha = 0.2f), MaterialTheme.colorScheme.onSurface)
}

@Composable
private fun blockColors(proposed: Boolean): ItemColors {
    val scheme = MaterialTheme.colorScheme
    return if (proposed) {
        ItemColors(PROPOSED_FILL, scheme.onSurface)
    } else {
        ItemColors(scheme.primaryContainer, scheme.onPrimaryContainer)
    }
}

/** A task at the time the user chose: the colour of its category, or the theme's. */
@Composable
private fun confirmedColors(own: Int): ItemColors =
    if (own == 0) {
        ItemColors(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.onPrimary)
    } else {
        solid(labelColor(own))
    }

private fun ItemColors.faded() =
    copy(container = container.copy(alpha = container.alpha * DONE_FILL), content = content.copy(alpha = DONE_TEXT))

/** The colour that marks the item in lists and month cells. */
@Composable
internal fun CalendarItem.markColor(): Color =
    when (type) {
        ItemType.EVENT -> labelColor(color ?: 0)
        ItemType.DEADLINE -> if (hardDeadline) AppTheme.semanticColors.negative else AppTheme.semanticColors.warning
        ItemType.ACTIVITY -> AppTheme.semanticColors.positive
        ItemType.BLOCK -> MaterialTheme.colorScheme.primary
        ItemType.RESERVED -> MaterialTheme.colorScheme.outline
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
