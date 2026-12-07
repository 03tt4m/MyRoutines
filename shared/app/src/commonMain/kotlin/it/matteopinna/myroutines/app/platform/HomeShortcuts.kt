package it.matteopinna.myroutines.app.platform

import androidx.compose.runtime.staticCompositionLocalOf

/** Opens the platform's way of adding a shortcut to the home screen; only Android has one (ADR 0028). */
fun interface HomeShortcuts {
    fun create()
}

val LocalHomeShortcuts = staticCompositionLocalOf<HomeShortcuts?> { null }
