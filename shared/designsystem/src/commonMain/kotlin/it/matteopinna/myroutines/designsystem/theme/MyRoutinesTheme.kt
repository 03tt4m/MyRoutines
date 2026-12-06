package it.matteopinna.myroutines.designsystem.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density as UnitDensity

enum class ThemeMode { SYSTEM, LIGHT, DARK, SCHEDULED }

val LocalPlatformStyle = staticCompositionLocalOf { PlatformStyle.DESKTOP }

@Composable
fun MyRoutinesTheme(
    style: PlatformStyle,
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    amoled: Boolean = false,
    density: Density = Density.STANDARD,
    accent: Color? = null,
    reducedMotion: Boolean = false,
    scheduledDark: Boolean = false,
    textSize: TextSize = TextSize.NORMAL,
    content: @Composable () -> Unit,
) {
    val dark =
        when (themeMode) {
            ThemeMode.SYSTEM -> isSystemInDarkTheme()

            ThemeMode.LIGHT -> false

            ThemeMode.DARK -> true

            // The caller recomputes this at every light/dark boundary (see rememberScheduledDark).
            ThemeMode.SCHEDULED -> scheduledDark
        }
    val resolvedAccent = accent ?: defaultAccent(style)
    val colorScheme =
        remember(style, dark, amoled, resolvedAccent) { colorSchemeOf(style, dark, amoled, resolvedAccent) }

    val system = LocalDensity.current
    val scaled = remember(system, textSize) { UnitDensity(system.density, system.fontScale * textSize.scale) }

    CompositionLocalProvider(
        LocalDensity provides scaled,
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

fun defaultAccent(style: PlatformStyle): Color = Accent.default(style).color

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
