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
            outline = Color(0xFF5C6672),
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
    val mobileDark =
        Neutrals(
            background = Color(0xFF1C1C1C),
            surfaceLowest = Color(0xFF141414),
            surfaceLow = Color(0xFF222222),
            surface = Color(0xFF262626),
            surfaceHigh = Color(0xFF2C2C2C),
            surfaceHighest = Color(0xFF323232),
            surfaceVariant = Color(0xFF2E2E2E),
            selection = Color(0xFF2C2C2C),
            outlineVariant = Color(0xFF464646),
            outline = Color(0xFF8C8C8C),
            onSurface = Color(0xFFE6E6E6),
            onSurfaceVariant = Color(0xFFC4C4C4),
        )
    val mobileLight =
        Neutrals(
            background = Color(0xFFEDEDED),
            surfaceLowest = Color(0xFFFFFFFF),
            surfaceLow = Color(0xFFF5F5F5),
            surface = Color(0xFFF1F1F1),
            surfaceHigh = Color(0xFFEAEAEA),
            surfaceHighest = Color(0xFFE4E4E4),
            surfaceVariant = Color(0xFFE0E0E0),
            selection = Color(0xFFEAEAEA),
            outlineVariant = Color(0xFFC8C8C8),
            outline = Color(0xFF7A7A7A),
            onSurface = Color(0xFF1C1C1C),
            onSurfaceVariant = Color(0xFF4A4A4A),
        )

    val defaultDesktopAccent = Color(0xFF7BE0B0)
    val defaultMobileAccent = Color(0xFF3F5BA9)

    /** Accent choices offered in settings; the first one per platform is the default. */
    val mobileAccents =
        listOf(
            Color(0xFF3F5BA9),
            Color(0xFF2F7A4F),
            Color(0xFFB03A47),
            Color(0xFF7A5A3A),
            Color(0xFFB4762B),
            Color(0xFF2C6E8F),
            Color(0xFF4A5D75),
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
