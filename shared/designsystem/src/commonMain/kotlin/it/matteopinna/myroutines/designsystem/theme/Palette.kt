package it.matteopinna.myroutines.designsystem.theme

import androidx.compose.ui.graphics.Color

/** Neutral surfaces from the style guide. Every role is set so Material never fills gaps with its purple. */
internal data class Neutrals(
    val background: Color,
    val surfaceLowest: Color,
    val surfaceLow: Color,
    val surface: Color,
    val surfaceHigh: Color,
    val surfaceHighest: Color,
    val surfaceVariant: Color,
    val selection: Color,
    val outlineVariant: Color,
    val outline: Color,
    val onSurface: Color,
    val onSurfaceVariant: Color,
)

internal object Palette {
    val desktopDark =
        Neutrals(
            background = Color(0xFF0E1116),
            surfaceLowest = Color(0xFF0E1116),
            surfaceLow = Color(0xFF171B22),
            surface = Color(0xFF1C222B),
            surfaceHigh = Color(0xFF222832),
            surfaceHighest = Color(0xFF283039),
            surfaceVariant = Color(0xFF252C36),
            selection = Color(0xFF222832),
            outlineVariant = Color(0xFF2A313C),
            outline = Color(0xFF707B88),
            onSurface = Color(0xFFE8EAED),
            onSurfaceVariant = Color(0xFF9AA3AE),
        )
    val desktopLight =
        Neutrals(
            background = Color(0xFFF3F5F8),
            surfaceLowest = Color(0xFFFFFFFF),
            surfaceLow = Color(0xFFFFFFFF),
            surface = Color(0xFFF8F9FB),
            surfaceHigh = Color(0xFFEDEFF3),
            surfaceHighest = Color(0xFFE6E9EE),
            surfaceVariant = Color(0xFFE6E9EE),
            selection = Color(0xFFE6E9EE),
            outlineVariant = Color(0xFFD5D9DF),
            outline = Color(0xFF7A828E),
            onSurface = Color(0xFF121417),
            onSurfaceVariant = Color(0xFF4A5260),
        )

    /** Chart series colours, identical on both platforms: a category keeps its colour everywhere. */
    val chart =
        listOf(
            Color(0xFF3B82F6),
            Color(0xFF10B981),
            Color(0xFFF59E0B),
            Color(0xFFEF4444),
            Color(0xFFA16207),
            Color(0xFFEC4899),
            Color(0xFF06B6D4),
            Color(0xFF84CC16),
            Color(0xFFF97316),
            Color(0xFF0369A1),
            Color(0xFF14B8A6),
            Color(0xFF64748B),
        )
}
