package it.matteopinna.myroutines.desktop

import androidx.compose.ui.window.Window
import com.sun.jna.Native

/**
 * Brings the window to the front even from the tray: Windows refuses to steal focus for a plain toFront,
 * so the window is briefly made always-on-top and then activated from the native side.
 */
internal fun java.awt.Window.bringToFront() {
    if (this is java.awt.Frame && extendedState and java.awt.Frame.ICONIFIED != 0) extendedState = java.awt.Frame.NORMAL
    val wasOnTop = isAlwaysOnTop
    isAlwaysOnTop = true
    toFront()
    requestFocus()
    isAlwaysOnTop = wasOnTop
    focusNativeWindow(this)
}

/**
 * Native activation: `SetForegroundWindow` is what really moves focus on Windows, where `requestFocus` alone
 * is ignored when the app comes from the tray or from a second start.
 *
 * The handle comes from the native toolkit (the AWT peers are not public API); when it cannot be read the
 * always-on-top trick above has already done most of the work.
 */
private fun focusNativeWindow(window: java.awt.Window) {
    val handle = window.nativeHandle() ?: return
    runCatching { Native.load("user32", InstanceUser32::class.java).SetForegroundWindow(handle) }
}

internal fun java.awt.Window.nativeHandle(): Long? =
    runCatching {
        val toolkit = java.awt.Toolkit.getDefaultToolkit()
        val method = toolkit.javaClass.getMethod("getWindowHandle", java.awt.Window::class.java)
        method.invoke(toolkit, this) as Long
    }.getOrNull()
