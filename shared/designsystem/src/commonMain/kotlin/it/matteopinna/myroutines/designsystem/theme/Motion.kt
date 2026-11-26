package it.matteopinna.myroutines.designsystem.theme

import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier

/**
 * True when the user asked for less movement (setting "Riduci movimento"). On Android the system
 * animation scale already shortens Compose animations; this flag covers Windows and the in-app choice.
 */
val LocalReducedMotion = staticCompositionLocalOf { false }

val AppTheme.reducedMotion: Boolean
    @Composable @ReadOnlyComposable
    get() = LocalReducedMotion.current

/** List item placement animation, switched off with reduced motion: rows jump to their place. */
@Composable
fun LazyItemScope.itemMotion(): Modifier =
    if (LocalReducedMotion.current) {
        Modifier.animateItem(fadeInSpec = null, placementSpec = null, fadeOutSpec = null)
    } else {
        Modifier.animateItem()
    }
