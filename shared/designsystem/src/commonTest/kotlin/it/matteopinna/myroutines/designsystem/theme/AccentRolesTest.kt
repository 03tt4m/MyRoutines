package it.matteopinna.myroutines.designsystem.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class AccentRolesTest {
    @Test
    fun lightAccentStaysUnchangedOnDarkDesktop() {
        val roles =
            accentRoles(
                Palette.defaultDesktopAccent,
                PlatformStyle.DESKTOP,
                dark = true,
                neutrals = Palette.desktopDark,
            )
        assertEquals(Palette.defaultDesktopAccent, roles.primary)
    }

    @Test
    fun lightAccentIsDarkenedOnLightDesktop() {
        val roles =
            accentRoles(
                Palette.defaultDesktopAccent,
                PlatformStyle.DESKTOP,
                dark = false,
                neutrals = Palette.desktopLight,
            )
        assertTrue(roles.primary.luminance() < Palette.defaultDesktopAccent.luminance())
    }

    @Test
    fun mobileDarkPrimaryIsLighterThanAccent() {
        val roles =
            accentRoles(Palette.defaultMobileAccent, PlatformStyle.MOBILE, dark = true, neutrals = Palette.mobileDark)
        assertTrue(roles.primary.luminance() > Palette.defaultMobileAccent.luminance())
    }

    @Test
    fun amoledBlackensOnlyTheBackground() {
        val scheme =
            colorSchemeOf(PlatformStyle.MOBILE, dark = true, amoled = true, accent = Palette.defaultMobileAccent)
        assertEquals(Color.Black, scheme.background)
        assertEquals(Palette.mobileDark.surfaceLow, scheme.surfaceContainerLow)
    }

    @Test
    fun mixHalfwayBetweenBlackAndWhiteIsGrey() {
        val grey = Color.Black.mix(Color.White, 0.5f)
        assertTrue(grey.red in 0.45f..0.55f)
    }
}
