package it.matteopinna.myroutines.designsystem.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/**
 * Colours that carry meaning, never decoration. They do not follow the accent.
 * positive = done / on track, negative = overdue / behind plan, neutral = planned / informational,
 * warning = deadline approaching. Red (`error`) stays reserved for real errors.
 */
@Immutable
data class SemanticColors(
    val positive: Color,
    val negative: Color,
    val neutral: Color,
    val warning: Color,
) {
    internal companion object {
        // On the near-black desktop dashboard "negative" is orange so it is not mistaken for an error.
        val desktopDark = SemanticColors(Color(0xFF7BE0B0), Color(0xFFFFAA6B), Color(0xFF9AB0CC), Color(0xFFFFD36B))
        val desktopLight = SemanticColors(Color(0xFF127A55), Color(0xFFB4441B), Color(0xFF4F6B8F), Color(0xFF9A6A00))

        fun of(dark: Boolean): SemanticColors = if (dark) desktopDark else desktopLight
    }
}

val LocalSemanticColors = staticCompositionLocalOf { SemanticColors.desktopDark }
