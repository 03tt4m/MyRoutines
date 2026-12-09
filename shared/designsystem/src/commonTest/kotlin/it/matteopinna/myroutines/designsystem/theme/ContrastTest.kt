package it.matteopinna.myroutines.designsystem.theme

import androidx.compose.ui.graphics.Color
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ContrastTest {
    private val variants =
        listOf(false, true).map { dark -> Pair(dark, "dark=$dark") }

    @Test
    fun ratioOfBlackOnWhiteIs21() {
        assertEquals(21f, contrastRatio(Color.Black, Color.White), 0.01f)
        assertEquals(1f, contrastRatio(Color.White, Color.White), 0.001f)
    }

    @Test
    fun bodyTextReachesAaOnEverySurface() {
        for ((dark, name) in variants) {
            val scheme = colorSchemeOf(dark, amoled = false, accent = defaultAccent())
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
        val scheme = colorSchemeOf(dark = true, amoled = true, accent = defaultAccent())
        assertTrue(contrastRatio(scheme.onSurface, scheme.background) >= CONTRAST_AA_TEXT)
        assertTrue(contrastRatio(scheme.onSurfaceVariant, scheme.background) >= CONTRAST_AA_TEXT)
    }

    @Test
    fun accentAndButtonLabelsAreReadable() {
        for ((dark, name) in variants) {
            val scheme = colorSchemeOf(dark, amoled = false, accent = defaultAccent())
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
        for ((dark, name) in variants) {
            for (accent in Accent.choices) {
                val scheme = colorSchemeOf(dark, amoled = false, accent = accent.color)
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
        for ((dark, name) in variants) {
            val scheme = colorSchemeOf(dark, amoled = false, accent = defaultAccent())
            val semantic = SemanticColors.of(dark)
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
        for ((dark, name) in variants) {
            val scheme = colorSchemeOf(dark, amoled = false, accent = defaultAccent())
            assertTrue(contrastRatio(scheme.outline, scheme.surfaceContainerLow) >= CONTRAST_AA_LARGE, "outline $name")
        }
    }
}
