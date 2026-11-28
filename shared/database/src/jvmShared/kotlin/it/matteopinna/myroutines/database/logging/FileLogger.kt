package it.matteopinna.myroutines.database.logging

import it.matteopinna.myroutines.core.logging.DiagnosticLog
import it.matteopinna.myroutines.core.logging.LogLevel
import it.matteopinna.myroutines.core.logging.Logger
import java.io.File
import kotlin.time.Clock

/**
 * Local log in the app's data folder (spec §1, §21): one current file and one previous file, each at most
 * [maxBytes], so the log never grows without bound. Nothing leaves the device; the user exports it from
 * Settings > Diagnostics. Lines also go to the console for development.
 */
class FileLogger(
    private val directory: File,
    private val clock: Clock = Clock.System,
    private val minLevel: LogLevel = LogLevel.INFO,
    private val maxBytes: Long = DEFAULT_MAX_BYTES,
) : Logger,
    DiagnosticLog {
    private val lock = Any()
    private val current get() = File(directory, CURRENT)
    private val previous get() = File(directory, PREVIOUS)

    override fun log(level: LogLevel, tag: String, message: String, throwable: Throwable?) {
        if (level < minLevel) return
        val line =
            buildString {
                append(clock.now())
                    .append(' ')
                    .append(level.name.first())
                    .append('/')
                    .append(tag)
                    .append(": ")
                append(message.replace('\n', ' '))
                if (throwable != null) {
                    append(" | ").append(throwable::class.simpleName).append(": ").append(throwable.message.orEmpty())
                    throwable.stackTrace.take(STACK_LINES).forEach { append("\n    at ").append(it) }
                }
                append('\n')
            }
        print(line)
        synchronized(lock) {
            runCatching {
                directory.mkdirs()
                if (current.length() + line.length > maxBytes) rotate()
                current.appendText(line)
            }
        }
    }

    override fun recentText(): String =
        synchronized(lock) {
            listOf(
                previous,
                current,
            ).filter { it.exists() }.joinToString("") { runCatching { it.readText() }.getOrDefault("") }
        }

    private fun rotate() {
        previous.delete()
        current.renameTo(previous)
    }

    private companion object {
        const val CURRENT = "myroutines.log"
        const val PREVIOUS = "myroutines.1.log"
        const val DEFAULT_MAX_BYTES = 256L * 1024
        const val STACK_LINES = 8
    }
}
