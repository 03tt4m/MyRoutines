package it.matteopinna.myroutines.app.lock

import androidx.compose.runtime.staticCompositionLocalOf
import it.matteopinna.myroutines.core.lock.DeviceAuthenticator

/** Null where the platform cannot ask for the device protection: then there is no lock. */
val LocalDeviceAuthenticator = staticCompositionLocalOf<DeviceAuthenticator?> { null }
