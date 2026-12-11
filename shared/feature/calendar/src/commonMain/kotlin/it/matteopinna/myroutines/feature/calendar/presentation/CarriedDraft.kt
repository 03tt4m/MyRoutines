package it.matteopinna.myroutines.feature.calendar.presentation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import it.matteopinna.myroutines.feature.calendar.data.DefaultCalendarSettings
import it.matteopinna.myroutines.feature.calendar.domain.CalendarEvent
import it.matteopinna.myroutines.feature.calendar.domain.DefaultCalendar
import it.matteopinna.myroutines.feature.calendar.domain.GoogleEventRepository
import org.koin.compose.koinInject

/** What was typed in a new event, carried to the editor of the calendar picked afterwards. */
internal class CarriedDraft {
    var event: CalendarEvent? = null
}

internal val LocalCarriedDraft = staticCompositionLocalOf { CarriedDraft() }

/** Fills the editor just opened with what was typed in the previous one, once. */
@Composable
internal fun AdoptCarriedDraft(ready: Boolean, update: ((CalendarEvent) -> CalendarEvent) -> Unit) {
    val carried = LocalCarriedDraft.current
    LaunchedEffect(ready) {
        val typed = carried.event
        if (!ready || typed == null) return@LaunchedEffect
        carried.event = null
        update {
            it.copy(
                title = typed.title,
                location = typed.location,
                notes = typed.notes,
                startDate = typed.startDate,
                startTime = typed.startTime,
                endDate = typed.endDate,
                endTime = typed.endTime,
                recurrence = typed.recurrence,
                kind = typed.kind,
                color = typed.color,
            )
        }
    }
}

/** Where new events go: the calendar chosen in the settings, if the app may write to it. */
@Composable
internal fun defaultGoogleCalendar(): String? {
    val google = koinInject<GoogleEventRepository>()
    val settings = koinInject<DefaultCalendarSettings>()
    val calendars by remember(google) { google.observeWritableCalendars() }.collectAsStateWithLifecycle(emptyList())
    val chosen by remember(settings) { settings.observe() }.collectAsStateWithLifecycle(DefaultCalendar.Primary)
    return chosen.calendarId(calendars)
}

internal fun newEventTarget(calendarId: String?, start: String): String =
    if (calendarId == null) {
        EditorTarget("", "", start).encode()
    } else {
        EditorTarget.newGoogle(calendarId, start).encode()
    }
