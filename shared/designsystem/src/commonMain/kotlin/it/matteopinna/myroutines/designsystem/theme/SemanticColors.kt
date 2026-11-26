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
        val mobileDark = SemanticColors(Color(0xFF5CBF8E), Color(0xFFF07A70), Color(0xFF9AB0CC), Color(0xFFF0B54A))
        val mobileLight = SemanticColors(Color(0xFF1E8E5A), Color(0xFFD93B3B), Color(0xFF4F6B8F), Color(0xFFB7791F))

        fun of(style: PlatformStyle, dark: Boolean): SemanticColors =
            when (style) {
                PlatformStyle.DESKTOP -> if (dark) desktopDark else desktopLight
                PlatformStyle.MOBILE -> if (dark) mobileDark else mobileLight
            }
    }
}

val LocalSemanticColors = staticCompositionLocalOf { SemanticColors.desktopDark }
