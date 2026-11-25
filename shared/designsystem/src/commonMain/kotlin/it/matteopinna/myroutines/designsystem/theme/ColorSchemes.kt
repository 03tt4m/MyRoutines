package it.matteopinna.myroutines.designsystem.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

internal fun neutralsOf(style: PlatformStyle, dark: Boolean): Neutrals =
    when (style) {
        PlatformStyle.DESKTOP -> if (dark) Palette.desktopDark else Palette.desktopLight
        PlatformStyle.MOBILE -> if (dark) Palette.mobileDark else Palette.mobileLight
    }

/** Full Material 3 scheme. AMOLED turns only the page background black; cards stay grey to remain visible. */
internal fun colorSchemeOf(style: PlatformStyle, dark: Boolean, amoled: Boolean, accent: Color): ColorScheme {
    val neutrals = neutralsOf(style, dark)
    val background = if (dark && amoled) Color.Black else neutrals.background
    val roles = accentRoles(accent, style, dark, neutrals)
    val error = if (dark) Color(0xFFFFB4AB) else Color(0xFFBA1A1A)
    val onError = if (dark) Color(0xFF690005) else Color.White
    val errorContainer = if (dark) Color(0xFF93000A) else Color(0xFFFFDAD6)
    val onErrorContainer = if (dark) Color(0xFFFFDAD6) else Color(0xFF410002)

    val onPrimary = roles.primary.contentColor()
    val base = if (dark) darkColorScheme() else lightColorScheme()
    return base.copy(
        primary = roles.primary,
        onPrimary = onPrimary,
        primaryContainer = roles.primaryContainer,
        onPrimaryContainer = neutrals.onSurface,
        inversePrimary = roles.primary,
        secondary = roles.primary,
        onSecondary = onPrimary,
        secondaryContainer = roles.secondaryContainer,
        onSecondaryContainer = neutrals.onSurface,
        tertiary = neutrals.onSurfaceVariant,
        onTertiary = background,
        tertiaryContainer = neutrals.surfaceHigh,
        onTertiaryContainer = neutrals.onSurface,
        background = background,
        onBackground = neutrals.onSurface,
        surface = background,
        onSurface = neutrals.onSurface,
        surfaceVariant = neutrals.surfaceVariant,
        onSurfaceVariant = neutrals.onSurfaceVariant,
        surfaceTint = Color.Transparent,
        inverseSurface = neutrals.onSurface,
        inverseOnSurface = background,
        error = error,
        onError = onError,
        errorContainer = errorContainer,
        onErrorContainer = onErrorContainer,
        outline = neutrals.outline,
        outlineVariant = neutrals.outlineVariant,
        scrim = Color.Black.copy(alpha = 0.5f),
        surfaceBright = neutrals.surfaceHigh,
        surfaceDim = background,
        surfaceContainerLowest = neutrals.surfaceLowest,
        surfaceContainerLow = neutrals.surfaceLow,
        surfaceContainer = neutrals.surface,
        surfaceContainerHigh = neutrals.surfaceHigh,
        surfaceContainerHighest = neutrals.surfaceHighest,
    )
}
