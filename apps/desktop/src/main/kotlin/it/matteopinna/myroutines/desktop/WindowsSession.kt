package it.matteopinna.myroutines.desktop

import com.sun.jna.Native
import com.sun.jna.Pointer
import com.sun.jna.win32.StdCallLibrary

/** Whether the Windows session is locked: then the app cannot switch to the input desktop. */
internal object WindowsSession {
    private const val DESKTOP_SWITCHDESKTOP = 0x0100

    @Suppress("FunctionName", "ktlint:standard:function-naming")
    private interface User32Desktop : StdCallLibrary {
        fun OpenInputDesktop(flags: Int, inherit: Boolean, access: Int): Pointer?

        fun SwitchDesktop(desktop: Pointer): Boolean

        fun CloseDesktop(desktop: Pointer): Boolean
    }

    private val user32 by lazy {
        runCatching { Native.load("user32", User32Desktop::class.java) }.getOrNull()
    }

    fun isLocked(): Boolean {
        val api = user32 ?: return false
        val desktop = api.OpenInputDesktop(0, false, DESKTOP_SWITCHDESKTOP) ?: return true
        return try {
            !api.SwitchDesktop(desktop)
        } finally {
            api.CloseDesktop(desktop)
        }
    }
}
