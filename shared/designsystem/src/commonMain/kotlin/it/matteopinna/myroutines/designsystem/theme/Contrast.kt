package it.matteopinna.myroutines.designsystem.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance

private const val FLARE = 0.05f

/** WCAG 2.x text contrast: AA asks 4.5 for body text and 3 for large text and icons. */
const val CONTRAST_AA_TEXT = 4.5f
const val CONTRAST_AA_LARGE = 3f

/** Contrast ratio between two opaque colours, from 1 (identical) to 21 (black on white). */
fun contrastRatio(a: Color, b: Color): Float {
    val lighter = maxOf(a.luminance(), b.luminance())
    val darker = minOf(a.luminance(), b.luminance())
    return (lighter + FLARE) / (darker + FLARE)
}
