package it.matteopinna.myroutines.feature.calendar.presentation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberUpdatedState
import it.matteopinna.myroutines.core.time.MINUTES_PER_DAY
import it.matteopinna.myroutines.core.time.MINUTES_PER_HOUR
import it.matteopinna.myroutines.feature.calendar.domain.CalendarEvent
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime

/** Where the event being edited sits on the grid, drawn as a ghost block while the form changes it. */
internal data class GridPreview(
    val start: LocalDateTime,
    val end: LocalDateTime,
    val color: Int = 0,
) {
    /** The minutes of [day] the preview covers; null when it does not touch that day. */
    fun minutesOn(day: LocalDate): IntRange? {
        if (end <= start || day < start.date || day > end.date) return null
        val from = if (day == start.date) start.time.toMinutes() else 0
        val to = if (day == end.date) end.time.toMinutes() else MINUTES_PER_DAY
        return if (to > from) from..to else null
    }
}

private fun LocalTime.toMinutes(): Int = hour * MINUTES_PER_HOUR + minute

internal fun CalendarEvent.toPreview(): GridPreview? {
    val from = startTime ?: return null
    val to = endTime ?: return null
    return GridPreview(LocalDateTime(startDate, from), LocalDateTime(endDate, to), color)
}

/** Tells the calendar where a new event is while its form is open, and clears it when the form goes away. */
@Composable
internal fun ReportPreview(event: CalendarEvent?, enabled: Boolean, onPreview: (GridPreview?) -> Unit) {
    val report = rememberUpdatedState(onPreview)
    val preview = event?.toPreview()?.takeIf { enabled }
    LaunchedEffect(preview) { report.value(preview) }
    DisposableEffect(Unit) { onDispose { report.value(null) } }
}
