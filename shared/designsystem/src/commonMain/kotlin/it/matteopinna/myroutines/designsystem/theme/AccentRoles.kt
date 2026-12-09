package it.matteopinna.myroutines.designsystem.theme

import androidx.compose.ui.graphics.Color

private const val DARK_PRIMARY_LIFT = 0.38f

internal data class AccentRoles(
    val primary: Color,
    val primaryContainer: Color,
    val secondaryContainer: Color,
)

/** Adapts the single user-chosen accent to the background, following the style guide rules. */
internal fun accentRoles(accent: Color, dark: Boolean, neutrals: Neutrals): AccentRoles {
    val primary =
        when {
            dark && !accent.isLight() -> accent.mix(Color.White, DARK_PRIMARY_LIFT)
            !dark && accent.isLight() -> accent.mix(Color.Black, 0.50f)
            else -> accent
        }
    val container = if (dark) accent.mix(neutrals.background, 0.72f) else accent.mix(Color.White, 0.84f)
    return AccentRoles(primary, container, neutrals.selection)
}
