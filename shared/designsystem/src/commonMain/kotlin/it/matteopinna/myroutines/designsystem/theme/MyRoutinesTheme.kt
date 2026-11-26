package it.matteopinna.myroutines.designsystem.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

enum class ThemeMode { SYSTEM, LIGHT, DARK }

val LocalPlatformStyle = staticCompositionLocalOf { PlatformStyle.DESKTOP }

@Composable
fun MyRoutinesTheme(
    style: PlatformStyle,
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    amoled: Boolean = false,
    density: Density = Density.STANDARD,
    accent: Color? = null,
    reducedMotion: Boolean = false,
    content: @Composable () -> Unit,
) {
    val dark =
        when (themeMode) {
            ThemeMode.SYSTEM -> isSystemInDarkTheme()
            ThemeMode.LIGHT -> false
            ThemeMode.DARK -> true
        }
    val resolvedAccent = accent ?: defaultAccent(style)
    val colorScheme =
        remember(style, dark, amoled, resolvedAccent) { colorSchemeOf(style, dark, amoled, resolvedAccent) }

    CompositionLocalProvider(
        LocalPlatformStyle provides style,
        LocalSemanticColors provides SemanticColors.of(style, dark),
        LocalSpacing provides Spacing.of(style, density),
        LocalReducedMotion provides reducedMotion,
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = typographyOf(style),
            shapes = shapesOf(style),
            content = content,
        )
    }
}

fun defaultAccent(style: PlatformStyle): Color =
    when (style) {
        PlatformStyle.DESKTOP -> Palette.defaultDesktopAccent
        PlatformStyle.MOBILE -> Palette.defaultMobileAccent
    }

/** Shortcuts to the app-specific tokens, next to MaterialTheme's own. */
object AppTheme {
    val semanticColors: SemanticColors
        @Composable @ReadOnlyComposable
        get() = LocalSemanticColors.current

    val spacing: Spacing
        @Composable @ReadOnlyComposable
        get() = LocalSpacing.current

    val platformStyle: PlatformStyle
        @Composable @ReadOnlyComposable
        get() = LocalPlatformStyle.current
}
