package it.matteopinna.myroutines.designsystem.theme

import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import it.matteopinna.myroutines.designsystem.resources.Res
import it.matteopinna.myroutines.designsystem.resources.space_grotesk
import org.jetbrains.compose.resources.Font

/** Tabular figures everywhere, so times and counters never make the text around them jump. */
private const val TABULAR_FIGURES = "tnum"

private fun TextStyle.tabular() = copy(fontFeatureSettings = TABULAR_FIGURES)

@Composable
internal fun typographyOf(style: PlatformStyle): Typography {
    val base = Typography()
    val tabular =
        Typography(
            displayLarge = base.displayLarge.tabular(),
            displayMedium = base.displayMedium.tabular(),
            displaySmall = base.displaySmall.tabular(),
            headlineLarge = base.headlineLarge.tabular(),
            headlineMedium = base.headlineMedium.tabular(),
            headlineSmall = base.headlineSmall.tabular(),
            titleLarge = base.titleLarge.tabular(),
            titleMedium = base.titleMedium.tabular(),
            titleSmall = base.titleSmall.tabular(),
            bodyLarge = base.bodyLarge.tabular(),
            bodyMedium = base.bodyMedium.tabular(),
            bodySmall = base.bodySmall.tabular(),
            labelLarge = base.labelLarge.tabular(),
            labelMedium = base.labelMedium.tabular(),
            labelSmall = base.labelSmall.tabular(),
        )
    if (style == PlatformStyle.MOBILE) return tabular

    // Desktop "Cruscotto": Space Grotesk 700 for titles and big numbers, system font for the rest.
    val display =
        FontFamily(
            Font(
                resource = Res.font.space_grotesk,
                weight = FontWeight.Bold,
                variationSettings = FontVariation.Settings(FontVariation.weight(700)),
            ),
        )

    fun TextStyle.display() = copy(fontFamily = display, fontWeight = FontWeight.Bold, letterSpacing = (-0.5).sp)
    return tabular.copy(
        displayLarge = tabular.displayLarge.display(),
        displayMedium = tabular.displayMedium.display(),
        displaySmall = tabular.displaySmall.display(),
        headlineLarge = tabular.headlineLarge.display(),
        headlineMedium = tabular.headlineMedium.display(),
        headlineSmall = tabular.headlineSmall.display(),
        titleLarge = tabular.titleLarge.display(),
        labelMedium = tabular.labelMedium.copy(fontWeight = FontWeight.SemiBold),
    )
}
