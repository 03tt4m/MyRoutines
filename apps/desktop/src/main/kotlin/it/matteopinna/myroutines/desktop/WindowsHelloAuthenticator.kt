package it.matteopinna.myroutines.desktop

import it.matteopinna.myroutines.core.lock.AuthResult
import it.matteopinna.myroutines.core.lock.DeviceAuthenticator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runInterruptible
import java.io.File
import java.io.IOException
import java.util.concurrent.TimeUnit

/**
 * Windows Hello through the Windows PowerShell that ships with the system, which can call the WinRT verifier
 * without adding a library (ADR 0030). The script only answers with its exit code.
 */
internal class WindowsHelloAuthenticator : DeviceAuthenticator {
    override suspend fun authenticate(reason: String): AuthResult =
        runInterruptible(Dispatchers.IO) { resultOf(run(reason)) }

    private fun run(reason: String): Int? {
        val root = System.getenv("SystemRoot") ?: return null
        val powershell = File(root, "System32/WindowsPowerShell/v1.0/powershell.exe")
        if (!powershell.isFile) return null
        val builder =
            ProcessBuilder(powershell.path, "-NoProfile", "-NonInteractive", "-Command", "-")
                .redirectOutput(ProcessBuilder.Redirect.DISCARD)
                .redirectError(ProcessBuilder.Redirect.DISCARD)
        builder.environment()[REASON_VARIABLE] = reason
        return try {
            val process = builder.start()
            try {
                process.outputStream.use { it.write(script().toByteArray()) }
                if (process.waitFor(TIMEOUT_MINUTES, TimeUnit.MINUTES)) process.exitValue() else null
            } finally {
                process.destroy()
            }
        } catch (_: IOException) {
            null
        }
    }

    private fun script(): String =
        checkNotNull(javaClass.getResource("/windows-hello.ps1")) { "windows-hello.ps1 missing" }.readText()

    private companion object {
        const val REASON_VARIABLE = "MYROUTINES_HELLO_REASON"
        const val TIMEOUT_MINUTES = 2L
    }
}

private const val EXIT_VERIFIED = 10
private const val EXIT_CANCELLED = 11
private const val EXIT_UNAVAILABLE = 12

/** The exit codes of windows-hello.ps1; anything else, or no answer, is an error. */
private fun resultOf(exitCode: Int?): AuthResult =
    when (exitCode) {
        EXIT_VERIFIED -> AuthResult.SUCCESS
        EXIT_CANCELLED -> AuthResult.CANCELLED
        EXIT_UNAVAILABLE -> AuthResult.UNAVAILABLE
        else -> AuthResult.ERROR
    }
