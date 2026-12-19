package it.matteopinna.myroutines.app.windows

import java.io.File
import java.io.IOException
import java.io.RandomAccessFile
import java.net.InetAddress
import java.net.ServerSocket
import java.net.Socket
import java.nio.channels.FileLock
import java.nio.channels.OverlappingFileLockException

/**
 * One app at a time on a data folder (E-A10-1). The first start holds a lock on a file in [directory] and listens
 * on a loopback port written next to it; a later start finds the lock taken, tells that port to show the window,
 * and gives up. The lock goes with the process, also when it crashes.
 */
class InstanceLock(
    private val directory: File,
) {
    private var lock: FileLock? = null
    private var server: ServerSocket? = null

    /** True when this process is the only one; [onShow] runs when a later start asks for the window. */
    fun acquire(onShow: () -> Unit): Boolean {
        val held =
            try {
                RandomAccessFile(File(directory, LOCK_FILE), "rw").channel.tryLock()
            } catch (_: OverlappingFileLockException) {
                null
            } catch (_: IOException) {
                // A folder that cannot be locked must not stop the app from starting.
                return true
            }
        if (held == null) {
            askToShow()
            return false
        }
        lock = held
        listen(onShow)
        return true
    }

    /** Lets the folder go: for tests, and for an orderly exit. */
    fun release() {
        runCatching { server?.close() }
        runCatching { lock?.channel()?.close() }
        lock = null
        server = null
    }

    private fun listen(onShow: () -> Unit) {
        val socket =
            runCatching { ServerSocket(0, BACKLOG, InetAddress.getLoopbackAddress()) }.getOrNull() ?: return
        server = socket
        File(directory, PORT_FILE).writeText(socket.localPort.toString())
        Thread(
            {
                while (!socket.isClosed) {
                    val client = runCatching { socket.accept() }.getOrNull() ?: break
                    val asked = runCatching { client.use { it.getInputStream().bufferedReader().readLine() } }
                    if (asked.getOrNull() == SHOW) onShow()
                }
            },
            "single-instance",
        ).apply {
            isDaemon = true
            start()
        }
    }

    private fun askToShow() {
        runCatching {
            val port = File(directory, PORT_FILE).readText().trim().toInt()
            Socket(InetAddress.getLoopbackAddress(), port).use { it.getOutputStream().write("$SHOW\n".toByteArray()) }
        }
    }

    private companion object {
        const val LOCK_FILE = "instance.lock"
        const val PORT_FILE = "instance.port"
        const val SHOW = "show"
        const val BACKLOG = 4
    }
}
