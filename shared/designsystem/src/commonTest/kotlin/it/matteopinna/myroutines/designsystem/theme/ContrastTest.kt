package it.matteopinna.myroutines.designsystem.theme

import androidx.compose.ui.graphics.Color
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ContrastTest {
    private val variants =
        PlatformStyle.entries.flatMap { style ->
            listOf(false, true).map { dark -> Triple(style, dark, "$style dark=$dark") }
        }

    @Test
    fun ratioOfBlackOnWhiteIs21() {
        assertEquals(21f, contrastRatio(Color.Black, Color.White), 0.01f)
        assertEquals(1f, contrastRatio(Color.White, Color.White), 0.001f)
    }

    @Test
    fun bodyTextReachesAaOnEverySurface() {
        for ((style, dark, name) in variants) {
            val scheme = colorSchemeOf(style, dark, amoled = false, accent = defaultAccent(style))
            val surfaces =
                listOf(
                    scheme.background,
                    scheme.surfaceContainerLow,
                    scheme.surfaceContainer,
                    scheme.surfaceContainerHigh,
                )
            for (surface in surfaces) {
                assertTrue(contrastRatio(scheme.onSurface, surface) >= CONTRAST_AA_TEXT, "onSurface $name")
                assertTrue(
                    contrastRatio(scheme.onSurfaceVariant, surface) >= CONTRAST_AA_TEXT,
                    "onSurfaceVariant $name",
                )
            }
        }
    }

    @Test
    fun amoledKeepsTextReadable() {
        for (style in PlatformStyle.entries) {
            val scheme = colorSchemeOf(style, dark = true, amoled = true, accent = defaultAccent(style))
            assertTrue(contrastRatio(scheme.onSurface, scheme.background) >= CONTRAST_AA_TEXT)
            assertTrue(contrastRatio(scheme.onSurfaceVariant, scheme.background) >= CONTRAST_AA_TEXT)
        }
    }

    @Test
    fun accentAndButtonLabelsAreReadable() {
        for ((style, dark, name) in variants) {
            val scheme = colorSchemeOf(style, dark, amoled = false, accent = defaultAccent(style))
            assertTrue(contrastRatio(scheme.onPrimary, scheme.primary) >= CONTRAST_AA_TEXT, "onPrimary $name")
            assertTrue(contrastRatio(scheme.primary, scheme.surfaceContainerLow) >= CONTRAST_AA_LARGE, "primary $name")
            assertTrue(
                contrastRatio(scheme.onSurface, scheme.secondaryContainer) >= CONTRAST_AA_TEXT,
                "selected row $name",
            )
        }
    }

    @Test
    fun everyAccentTheUserCanPickKeepsButtonsReadable() {
        for ((style, dark, name) in variants) {
            for (accent in Accent.choices(style)) {
                val scheme = colorSchemeOf(style, dark, amoled = false, accent = accent.color)
                val label = "$name ${accent.name}"
                assertTrue(contrastRatio(scheme.onPrimary, scheme.primary) >= CONTRAST_AA_TEXT, "onPrimary $label")
                assertTrue(
                    contrastRatio(scheme.primary, scheme.surfaceContainerLow) >= CONTRAST_AA_LARGE,
                    "primary $label",
                )
                assertTrue(
                    contrastRatio(scheme.onSurface, scheme.secondaryContainer) >= CONTRAST_AA_TEXT,
                    "selected row $label",
                )
            }
        }
    }

    @Test
    fun semanticColorsAreReadableOnCards() {
        for ((style, dark, name) in variants) {
            val scheme = colorSchemeOf(style, dark, amoled = false, accent = defaultAccent(style))
            val semantic = SemanticColors.of(style, dark)
            listOf(semantic.positive, semantic.negative, semantic.neutral, semantic.warning).forEachIndexed {
                i,
                color,
                ->
                assertTrue(
                    contrastRatio(color, scheme.surfaceContainerLow) >= CONTRAST_AA_TEXT,
                    "semantic #$i $name ${contrastRatio(color, scheme.surfaceContainerLow)}",
                )
            }
        }
    }

    @Test
    fun fieldBordersAreVisible() {
        for ((style, dark, name) in variants) {
            val scheme = colorSchemeOf(style, dark, amoled = false, accent = defaultAccent(style))
            assertTrue(contrastRatio(scheme.outline, scheme.surfaceContainerLow) >= CONTRAST_AA_LARGE, "outline $name")
        }
    }
}
