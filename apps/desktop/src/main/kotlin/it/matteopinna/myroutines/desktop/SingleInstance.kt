package it.matteopinna.myroutines.desktop

import com.sun.jna.Library
import com.sun.jna.Native
import com.sun.jna.Pointer
import com.sun.jna.Structure
import java.awt.Frame
import java.awt.Window

/**
 * One instance only: the first start owns a named atom and a hidden message window; a later start posts
 * [WM_SHOW] to it and exits. The running window is restored - also from the tray or when minimised - and gets
 * the focus, so the user sees the instance it already had.
 */
internal object SingleInstance {
    /** `WM_APP + 1`: "the user started the app again". */
    private const val WM_SHOW = 0x8001

    /** The atom name is per user session, so two accounts on the same PC do not block each other. */
    private const val ATOM_NAME = "Local\\MyRoutinesSingleInstance"

    /** Any window works as the receiver, as long as it is hidden. */
    private const val OWNER_TITLE = "MyRoutines single instance"

    fun acquire(): Boolean {
        if (!System.getProperty("os.name").orEmpty().startsWith("Windows")) return true
        return runCatching {
            val user32 = Native.load("user32", InstanceUser32::class.java)
            if (user32.FindAtomW(ATOM_NAME) != 0) {
                user32.PostMessageW(user32.FindWindowW(null, OWNER_TITLE), WM_SHOW, null, null)
                false
            } else {
                user32.AddAtomW(ATOM_NAME)
                startOwner(user32)
                true
            }
        }.getOrDefault(true)
    }

    /** Keeps the hidden window alive for the whole run; the thread is a daemon and dies with the process. */
    private fun startOwner(user32: InstanceUser32) {
        val owner = Window(null as Frame?)
        Thread(
            {
                val message = InstanceMsg()
                while (user32.GetMessageW(message, owner.nativeHandle() ?: 0L, 0, 0) > 0) {
                    if (message.message == WM_SHOW) raiseWindows()
                }
            },
            "single-instance",
        ).apply {
            isDaemon = true
            start()
        }
    }

    /** Restores the main window, minimised or hidden in the tray, and gives it the focus. */
    private fun raiseWindows() {
        Window.getWindows().firstOrNull { it is Frame }?.let { window -> window.bringToFront() }
    }
}

/** The Win32 calls of the single instance (the hotkey backend declares the ones it needs). */
@Suppress("FunctionNaming", "FunctionName", "VariableNaming") // Names fixed by the Win32 API.
@Suppress("ktlint:standard:function-naming")
internal interface InstanceUser32 : Library {
    fun AddAtomW(name: String): Int

    fun FindAtomW(name: String): Int

    fun FindWindowW(className: String?, windowName: String?): Pointer?

    fun PostMessageW(hWnd: Pointer?, message: Int, wParam: Pointer?, lParam: Pointer?): Boolean

    fun GetMessageW(message: InstanceMsg, hWnd: Long, min: Int, max: Int): Int

    /** `SetForegroundWindow`: what really moves focus on Windows, where requestFocus alone is ignored. */
    fun SetForegroundWindow(hWnd: Long): Boolean
}

/** `MSG`, with the fields the single instance reads. */
@Suppress("FunctionNaming", "FunctionName", "VariableNaming") // Names fixed by the Win32 API.
@Suppress("ktlint:standard:property-naming")
@Structure.FieldOrder("hwnd", "message", "wParam", "lParam", "time", "pt_x", "pt_y")
internal class InstanceMsg : Structure() {
    @JvmField var hwnd: Pointer? = null

    @JvmField var message: Int = 0

    @JvmField var wParam: Pointer? = null

    @JvmField var lParam: Pointer? = null

    @JvmField var time: Int = 0

    @JvmField var pt_x: Int = 0

    @JvmField var pt_y: Int = 0
}
