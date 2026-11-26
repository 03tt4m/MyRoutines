package it.matteopinna.myroutines.designsystem.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance

internal const val LIGHT_ACCENT_LUMINANCE = 0.45f

/** "Mix X% with [other]" per sRGB channel: 0% returns this colour, 100% returns [other]. */
internal fun Color.mix(other: Color, fraction: Float): Color =
    Color(
        red = red + (other.red - red) * fraction,
        green = green + (other.green - green) * fraction,
        blue = blue + (other.blue - blue) * fraction,
        alpha = alpha,
    )

internal fun Color.isLight(): Boolean = luminance() > LIGHT_ACCENT_LUMINANCE

/** Text colour with enough contrast on this background. */
internal fun Color.contentColor(): Color {
    val dark = Color(0xFF121417)
    return if (contrastRatio(this, dark) >= contrastRatio(this, Color.White)) dark else Color.White
}
