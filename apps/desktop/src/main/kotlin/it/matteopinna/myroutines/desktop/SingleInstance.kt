package it.matteopinna.myroutines.desktop

import com.sun.jna.Library
import it.matteopinna.myroutines.app.windows.InstanceLock
import java.awt.EventQueue
import java.awt.Frame
import java.awt.Window

/**
 * One instance only (E-A10-1): the first start locks the data folder; a later start asks it to show its window
 * and exits. The running window is restored - also from the tray or when minimised - and gets the focus, so the
 * user sees the instance it already had.
 */
internal object SingleInstance {
    /** Held for the whole run: the lock lives as long as this process. */
    private val lock = InstanceLock(DesktopPaths.dataDirectory())

    fun acquire(): Boolean = lock.acquire(::raiseWindows)

    /** Restores the main window, minimised or hidden in the tray, and gives it the focus. */
    private fun raiseWindows() {
        EventQueue.invokeLater { Window.getWindows().firstOrNull { it is Frame }?.bringToFront() }
    }
}

/** The Win32 call that moves the focus (the hotkey backend declares the ones it needs). */
@Suppress("ktlint:standard:function-naming", "FunctionNaming") // Names fixed by the Win32 API.
internal interface InstanceUser32 : Library {
    /** `SetForegroundWindow`: what really moves focus on Windows, where requestFocus alone is ignored. */
    fun SetForegroundWindow(hWnd: Long): Boolean
}
