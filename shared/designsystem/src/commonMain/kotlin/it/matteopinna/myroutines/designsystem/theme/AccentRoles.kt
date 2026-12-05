package it.matteopinna.myroutines.designsystem.theme

import androidx.compose.ui.graphics.Color

private const val DARK_PRIMARY_LIFT = 0.38f
private const val DARK_CONTAINER_SHADE = 0.48f
private const val DARK_SECONDARY_SHADE = 0.58f
private const val LIGHT_CONTAINER_TINT = 0.82f
private const val LIGHT_SECONDARY_TINT = 0.86f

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
                    dark && !accent.isLight() -> accent.mix(Color.White, DARK_PRIMARY_LIFT)
                    !dark && accent.isLight() -> accent.mix(Color.Black, 0.50f)
                    else -> accent
                }
            val container = if (dark) accent.mix(neutrals.background, 0.72f) else accent.mix(Color.White, 0.84f)
            AccentRoles(primary, container, neutrals.selection)
        }

        PlatformStyle.MOBILE -> {
            if (dark) {
                AccentRoles(
                    primary = accent.mix(Color.White, DARK_PRIMARY_LIFT),
                    primaryContainer = accent.mix(Color.Black, DARK_CONTAINER_SHADE),
                    secondaryContainer = accent.mix(Color.Black, DARK_SECONDARY_SHADE),
                )
            } else {
                AccentRoles(
                    primary = accent,
                    primaryContainer = accent.mix(Color.White, LIGHT_CONTAINER_TINT),
                    secondaryContainer = accent.mix(Color.White, LIGHT_SECONDARY_TINT),
                )
            }
        }
    }
