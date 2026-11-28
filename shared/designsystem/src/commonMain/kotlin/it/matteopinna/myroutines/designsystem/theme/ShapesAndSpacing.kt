package it.matteopinna.myroutines.designsystem.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Radii: chips 6, fields and buttons 10, cards 14, large panels 18 (desktop) / 20 (mobile), dialogs 28. */
internal fun shapesOf(style: PlatformStyle) =
    Shapes(
        extraSmall = RoundedCornerShape(6.dp),
        small = RoundedCornerShape(10.dp),
        medium = RoundedCornerShape(14.dp),
        large = RoundedCornerShape(if (style == PlatformStyle.DESKTOP) 18.dp else 20.dp),
        extraLarge = RoundedCornerShape(28.dp),
    )

@Immutable
data class Spacing(
    val pageHorizontal: Dp,
    val pageTop: Dp,
    val cardGap: Dp,
    val sectionGap: Dp,
    val cardPadding: Dp,
    val denseRowGap: Dp,
    /** Between an icon and its label, or chips in a tight row. */
    val tight: Dp = 4.dp,
    /** Between related items of one group: buttons, fields, chips. */
    val item: Dp = 8.dp,
    /** Between groups inside one card or panel. */
    val group: Dp = 12.dp,
) {
    /** Page margins stay put: density only changes the space between and inside elements. */
    private fun scaled(factor: Float) =
        copy(
            cardGap = cardGap * factor,
            sectionGap = sectionGap * factor,
            cardPadding = cardPadding * factor,
            denseRowGap = denseRowGap * factor,
            tight = tight * factor,
            item = item * factor,
            group = group * factor,
        )

    internal companion object {
        val desktop =
            Spacing(
                pageHorizontal = 28.dp,
                pageTop = 24.dp,
                cardGap = 12.dp,
                sectionGap = 24.dp,
                cardPadding = 16.dp,
                denseRowGap = 6.dp,
            )
        val mobile =
            Spacing(
                pageHorizontal = 16.dp,
                pageTop = 24.dp,
                cardGap = 8.dp,
                sectionGap = 20.dp,
                cardPadding = 16.dp,
                denseRowGap = 6.dp,
            )

        fun of(style: PlatformStyle, density: Density = Density.STANDARD): Spacing {
            val base = if (style == PlatformStyle.DESKTOP) desktop else mobile
            return if (density == Density.STANDARD) base else base.scaled(density.factor)
        }
    }
}

val LocalSpacing = staticCompositionLocalOf { Spacing.desktop }
