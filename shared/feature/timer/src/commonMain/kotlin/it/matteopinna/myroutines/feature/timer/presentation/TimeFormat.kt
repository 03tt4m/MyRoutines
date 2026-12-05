package it.matteopinna.myroutines.feature.timer.presentation

import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Duration
import kotlin.time.Instant

private const val SECONDS_PER_MINUTE = 60

/** "4:05", "25:00", "1:02:03". Seconds are whole: remaining time rounds up, so a countdown never shows 0:00 early. */
fun clockText(duration: Duration, roundUp: Boolean = false): String {
    val millis = duration.inWholeMilliseconds.coerceAtLeast(0)
    val totalSeconds = if (roundUp) (millis + 999) / 1000 else millis / 1000
    val hours = totalSeconds / 3600
    val minutes = totalSeconds % 3600 / 60
    val seconds = totalSeconds % 60
    return if (hours > 0) "$hours:${minutes.pad()}:${seconds.pad()}" else "$minutes:${seconds.pad()}"
}

/** "45 s", "25 min", "1 h", "1 h 5 min". */
fun durationText(duration: Duration): String {
    val totalSeconds = duration.inWholeSeconds.coerceAtLeast(0)
    if (totalSeconds < SECONDS_PER_MINUTE) return "$totalSeconds s"
    val totalMinutes = totalSeconds / 60
    val hours = totalMinutes / 60
    val minutes = totalMinutes % 60
    return when {
        hours == 0L -> "$minutes min"
        minutes == 0L -> "$hours h"
        else -> "$hours h $minutes min"
    }
}

/** "09:05" in the device time zone. */
fun timeText(instant: Instant, timeZone: TimeZone): String {
    val time = instant.toLocalDateTime(timeZone).time
    return "${time.hour.toLong().pad()}:${time.minute.toLong().pad()}"
}

private fun Long.pad(): String = toString().padStart(2, '0')
