package it.matteopinna.myroutines.designsystem.theme

import androidx.compose.ui.graphics.Color

/**
 * The one accent the user picks (style guide: "Ce n'è uno solo, scelto dall'utente"). Each colour adapts to
 * light and dark in [accentRoles]; colours with a meaning never follow it.
 */
enum class Accent(
    val color: Color,
) {
    MINT(Color(0xFF7BE0B0)),
    BLUE(Color(0xFF3F5BA9)),
    GREEN(Color(0xFF2F7A4F)),
    RED(Color(0xFFB03A47)),
    BROWN(Color(0xFF7A5A3A)),
    AMBER(Color(0xFFB4762B)),
    TEAL(Color(0xFF2C6E8F)),
    SLATE(Color(0xFF4A5D75)),
    ;

    companion object {
        /** The choices in the order shown. Mint is the default on every platform: one visual style. */
        val choices: List<Accent> = entries.toList()

        val default: Accent = MINT

        fun fromStorage(value: String?): Accent? = entries.firstOrNull { it.name == value }
    }
}
