package it.matteopinna.myroutines.designsystem.theme

import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import it.matteopinna.myroutines.designsystem.resources.Res
import it.matteopinna.myroutines.designsystem.resources.commissioner
import it.matteopinna.myroutines.designsystem.resources.space_grotesk
import it.matteopinna.myroutines.designsystem.resources.space_mono
import org.jetbrains.compose.resources.Font

/** Tabular figures everywhere, so times and counters never make the text around them jump. */
private const val TABULAR_FIGURES = "tnum"

private val WEIGHTS = listOf(FontWeight.Normal, FontWeight.Medium, FontWeight.SemiBold, FontWeight.Bold)

private fun TextStyle.tabular() = copy(fontFeatureSettings = TABULAR_FIGURES)

// Readability: no text below 13 sp, and body text one step above Material's defaults.
private val SMALL = 13.sp to 18.sp
private val BODY_MEDIUM = 15.sp to 21.sp
private val TITLE_SMALL = 15.sp to 21.sp

private fun TextStyle.sized(size: Pair<TextUnit, TextUnit>) = copy(fontSize = size.first, lineHeight = size.second)

/** Commissioner for text and controls: one family for every platform. */
@Composable
private fun textFamily(): FontFamily =
    FontFamily(
        WEIGHTS.map { weight ->
            Font(
                resource = Res.font.commissioner,
                weight = weight,
                variationSettings = FontVariation.Settings(FontVariation.weight(weight.weight)),
            )
        },
    )

/** Space Grotesk, bold, for page titles and big numbers. */
@Composable
private fun displayFamily(): FontFamily =
    FontFamily(
        Font(
            resource = Res.font.space_grotesk,
            weight = FontWeight.Bold,
            variationSettings = FontVariation.Settings(FontVariation.weight(FontWeight.Bold.weight)),
        ),
    )

/** Space Mono, for keyboard shortcuts and codes. */
@Composable
fun monoFontFamily(): FontFamily = FontFamily(Font(resource = Res.font.space_mono))

@Composable
internal fun typographyOf(): Typography {
    val base = Typography()
    val text = textFamily()
    val display = displayFamily()

    fun TextStyle.body() = copy(fontFamily = text).tabular()

    fun TextStyle.display() =
        copy(fontFamily = display, fontWeight = FontWeight.Bold, letterSpacing = (-0.5).sp).tabular()
    return Typography(
        displayLarge = base.displayLarge.display(),
        displayMedium = base.displayMedium.display(),
        displaySmall = base.displaySmall.display(),
        headlineLarge = base.headlineLarge.display(),
        headlineMedium = base.headlineMedium.display(),
        headlineSmall = base.headlineSmall.display(),
        titleLarge = base.titleLarge.display(),
        titleMedium = base.titleMedium.body(),
        titleSmall = base.titleSmall.body().sized(TITLE_SMALL),
        bodyLarge = base.bodyLarge.body(),
        bodyMedium = base.bodyMedium.body().sized(BODY_MEDIUM),
        bodySmall = base.bodySmall.body().sized(SMALL),
        labelLarge = base.labelLarge.body(),
        labelMedium =
            base.labelMedium
                .body()
                .sized(SMALL)
                .copy(fontWeight = FontWeight.SemiBold),
        labelSmall = base.labelSmall.body().sized(SMALL),
    )
}
