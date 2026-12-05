package it.matteopinna.myroutines.desktop

import com.sun.jna.Library
import com.sun.jna.Native
import com.sun.jna.Pointer
import com.sun.jna.Structure
import it.matteopinna.myroutines.app.windows.HotkeyBackend
import it.matteopinna.myroutines.app.windows.KeyChord
import it.matteopinna.myroutines.app.windows.windowsModifiers
import it.matteopinna.myroutines.app.windows.windowsVirtualKey
import java.util.concurrent.CountDownLatch
import java.util.concurrent.FutureTask
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.TimeUnit
import kotlin.concurrent.thread

@Suppress("FunctionNaming", "FunctionName", "VariableNaming") // Names fixed by the Win32 API.
@Suppress("ktlint:standard:function-naming")
private interface User32 : Library {
    fun RegisterHotKey(hWnd: Pointer?, id: Int, modifiers: Int, virtualKey: Int): Boolean

    fun UnregisterHotKey(hWnd: Pointer?, id: Int): Boolean

    fun GetMessageW(msg: Msg, hWnd: Pointer?, min: Int, max: Int): Int

    fun PeekMessageW(msg: Msg, hWnd: Pointer?, min: Int, max: Int, remove: Int): Boolean

    fun PostThreadMessageW(threadId: Int, message: Int, wParam: Pointer?, lParam: Pointer?): Boolean
}

@Suppress("FunctionNaming", "FunctionName", "VariableNaming") // Names fixed by the Win32 API.
@Suppress("ktlint:standard:function-naming")
private interface Kernel32 : Library {
    fun GetCurrentThreadId(): Int
}

// JNA requires a public Structure class with public fields: a package-private class makes field access
// fail on modern JDKs ("Exception reading field 'hwnd'"). Keep this public.
@Structure.FieldOrder("hwnd", "message", "wParam", "lParam", "time", "x", "y")
class Msg : Structure() {
    @JvmField var hwnd: Pointer? = null

    @JvmField var message: Int = 0

    @JvmField var wParam: Pointer? = null

    @JvmField var lParam: Pointer? = null

    @JvmField var time: Int = 0

    @JvmField var x: Int = 0

    @JvmField var y: Int = 0
}

private const val WM_HOTKEY = 0x0312
private const val WM_APP = 0x8000
private const val PM_NOREMOVE = 0
private const val START_TIMEOUT_S = 5L

/**
 * RegisterHotKey on a dedicated thread: Windows delivers WM_HOTKEY to the thread that registered, so that
 * thread owns a message loop and runs the (un)registrations that other threads post to it.
 */
class Win32HotkeyBackend private constructor() : HotkeyBackend {
    override val isSupported = true
    override var onPressed: (Int) -> Unit = {}

    private val user32 = Native.load("user32", User32::class.java)
    private val tasks = LinkedBlockingQueue<Runnable>()
    private var threadId = 0

    private fun startLoop() {
        val ready = CountDownLatch(1)
        thread(isDaemon = true, name = "global-hotkeys") {
            val msg = Msg()
            threadId = Native.load("kernel32", Kernel32::class.java).GetCurrentThreadId()
            user32.PeekMessageW(msg, null, 0, 0, PM_NOREMOVE) // creates the thread's message queue
            ready.countDown()
            while (user32.GetMessageW(msg, null, 0, 0) > 0) {
                when (msg.message) {
                    WM_HOTKEY -> onPressed(Pointer.nativeValue(msg.wParam).toInt())
                    WM_APP -> generateSequence { tasks.poll() }.forEach(Runnable::run)
                }
            }
        }
        check(ready.await(START_TIMEOUT_S, TimeUnit.SECONDS)) { "hotkey thread did not start" }
    }

    private fun <T> onLoopThread(block: () -> T): T {
        val task = FutureTask(block)
        tasks.add(task)
        user32.PostThreadMessageW(threadId, WM_APP, null, null)
        return task.get(START_TIMEOUT_S, TimeUnit.SECONDS)
    }

    override fun register(id: Int, chord: KeyChord): Boolean {
        val key = chord.windowsVirtualKey() ?: return false
        return onLoopThread { user32.RegisterHotKey(null, id, chord.windowsModifiers(), key) }
    }

    override fun unregister(id: Int) {
        onLoopThread { user32.UnregisterHotKey(null, id) }
    }

    companion object {
        /** Null when not on Windows or user32 cannot be loaded: the app then runs without global shortcuts. */
        fun createOrNull(): Win32HotkeyBackend? {
            if (!System.getProperty("os.name").orEmpty().startsWith("Windows")) return null
            return runCatching { Win32HotkeyBackend().also { it.startLoop() } }.getOrNull()
        }
    }
}
