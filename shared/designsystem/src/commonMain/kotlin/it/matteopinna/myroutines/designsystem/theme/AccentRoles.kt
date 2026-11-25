package it.matteopinna.myroutines.designsystem.theme

import androidx.compose.ui.graphics.Color

internal data class AccentRoles(
    val primary: Color,
    val primaryContainer: Color,
    val secondaryContainer: Color,
)

/** Adapts the single user-chosen accent to the background, following the style guide rules. */
internal fun accentRoles(accent: Color, style: PlatformStyle, dark: Boolean, neutrals: Neutrals): AccentRoles =
    when (style) {
        PlatformStyle.DESKTOP -> {
            val primary =
                when {
                    dark && !accent.isLight() -> accent.mix(Color.White, 0.38f)
                    !dark && accent.isLight() -> accent.mix(Color.Black, 0.50f)
                    else -> accent
                }
            val container = if (dark) accent.mix(neutrals.background, 0.72f) else accent.mix(Color.White, 0.84f)
            AccentRoles(primary, container, neutrals.selection)
        }

        PlatformStyle.MOBILE -> {
            if (dark) {
                AccentRoles(
                    primary = accent.mix(Color.White, 0.38f),
                    primaryContainer = accent.mix(Color.Black, 0.48f),
                    secondaryContainer = accent.mix(Color.Black, 0.58f),
                )
            } else {
                AccentRoles(
                    primary = accent,
                    primaryContainer = accent.mix(Color.White, 0.82f),
                    secondaryContainer = accent.mix(Color.White, 0.86f),
                )
            }
        }
    }
