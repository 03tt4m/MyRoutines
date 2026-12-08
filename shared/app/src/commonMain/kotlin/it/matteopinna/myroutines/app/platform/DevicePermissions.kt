package it.matteopinna.myroutines.app.platform

import androidx.compose.runtime.compositionLocalOf

/** What the phone can refuse and the app needs to alert on time. */
enum class DevicePermission {
    NOTIFICATIONS,
    EXACT_ALARMS,
    BATTERY,
}

/** The state of each permission and the system screen that changes it. */
interface DevicePermissions {
    fun isGranted(permission: DevicePermission): Boolean

    fun open(permission: DevicePermission)

    /** True until the explanation of the first start has been answered. */
    val introPending: Boolean

    fun introDone()
}

/** Null on Windows, where there is nothing to ask. */
val LocalDevicePermissions = compositionLocalOf<DevicePermissions?> { null }
