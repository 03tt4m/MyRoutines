package it.matteopinna.myroutines.app.privacy

import androidx.compose.runtime.staticCompositionLocalOf
import it.matteopinna.myroutines.designsystem.settings.SettingsSection

/** Jumps from a settings page to another one of the hub. */
val LocalOpenSettings = staticCompositionLocalOf<(SettingsSection) -> Unit> { {} }

/** Opens the system page with the permissions of the app; null where the system has none (Windows). */
val LocalSystemPermissions = staticCompositionLocalOf<(() -> Unit)?> { null }
