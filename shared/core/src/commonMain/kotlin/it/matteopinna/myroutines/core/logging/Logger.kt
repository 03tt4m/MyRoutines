package it.matteopinna.myroutines.core.logging

enum class LogLevel { DEBUG, INFO, WARN, ERROR }

/** Local-only structured logging. Nothing leaves the device (spec: no telemetry). */
interface Logger {
    fun log(level: LogLevel, tag: String, message: String, throwable: Throwable? = null)

    fun debug(tag: String, message: String) = log(LogLevel.DEBUG, tag, message)

    fun info(tag: String, message: String) = log(LogLevel.INFO, tag, message)

    fun warn(tag: String, message: String, throwable: Throwable? = null) = log(LogLevel.WARN, tag, message, throwable)

    fun error(tag: String, message: String, throwable: Throwable? = null) = log(LogLevel.ERROR, tag, message, throwable)
}

class ConsoleLogger(
    private val minLevel: LogLevel = LogLevel.DEBUG,
) : Logger {
    override fun log(level: LogLevel, tag: String, message: String, throwable: Throwable?) {
        if (level < minLevel) return
        println("${level.name.first()}/$tag: $message")
        throwable?.printStackTrace()
    }
}
