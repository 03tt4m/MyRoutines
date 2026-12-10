package it.matteopinna.myroutines.feature.calendar.data

import it.matteopinna.myroutines.core.calendar.GoogleEventColors
import it.matteopinna.myroutines.core.project.ProjectCalendarEventReference
import it.matteopinna.myroutines.core.time.ZoneProvider
import it.matteopinna.myroutines.database.SelectEventsBetween
import it.matteopinna.myroutines.database.SelectGoogleEvent
import it.matteopinna.myroutines.feature.calendar.domain.CalendarEvent
import it.matteopinna.myroutines.feature.calendar.domain.CalendarItem
import it.matteopinna.myroutines.feature.calendar.domain.GoogleCalendarRef
import it.matteopinna.myroutines.feature.calendar.domain.GoogleEvent
import it.matteopinna.myroutines.feature.calendar.domain.ItemRef
import it.matteopinna.myroutines.feature.calendar.domain.ItemType
import it.matteopinna.myroutines.feature.calendar.domain.Recurrence
import kotlinx.datetime.TimeZone

/** From cache rows to what the calendar shows, honouring the privacy chosen for each calendar. */
internal class GoogleEventMapper(
    private val zones: ZoneProvider,
    private val rules: GoogleSeriesRules,
) {
    fun SelectEventsBetween.toItem(zone: TimeZone, busyLabel: String, untitled: String): CalendarItem {
        val allDay = start_date != null
        val (start, end) = googleSpan(start_date, end_date, start_at, end_at, zone)
        return CalendarItem(
            key = "google-$id",
            ref = ItemRef.Google(id),
            type = if (busy == 1L && in_planner == 1L) ItemType.GOOGLE else ItemType.GOOGLE_FREE,
            title =
                when (privacy) {
                    PRIVACY_BUSY -> busyLabel
                    else -> title.ifBlank { untitled }
                },
            start = start,
            end = end,
            allDay = allDay,
            color =
                label_color?.toInt()?.takeIf { it != 0 }
                    ?: GoogleEventColors.argbOf(color_id).takeIf { it != 0 }
                    ?: calendar_color.toInt(),
            calendarColor = calendar_color.toInt(),
            recurring = recurring_id != null,
            location = if (privacy == PRIVACY_FULL) location else "",
            editable =
                privacy == PRIVACY_FULL && writable == 1L && access_role in WRITER_ROLES && can_edit == 1L &&
                    guests == 0L,
            projectReference =
                google_id
                    ?.takeIf { it.isNotBlank() }
                    ?.let { ProjectCalendarEventReference.google(calendar_google_id, it) },
        )
    }

    fun SelectGoogleEvent.toDomain(): GoogleEvent {
        val zone = zones.current()
        val (start, end) = googleSpan(start_date, end_date, start_at, end_at, zone)
        val allDay = start_date != null
        val masked = privacy != PRIVACY_FULL
        val rule = rules.read(recurring_id, pending_rule ?: series_rule, start_date, start_at, time_zone)
        val event =
            CalendarEvent(
                id = id,
                title = if (privacy == PRIVACY_BUSY) "" else title,
                startDate = start.date,
                startTime = if (allDay) null else start.time,
                endDate = end.date,
                endTime = if (allDay) null else end.time,
                timeZone = zone,
                notes = if (masked) "" else notes,
                location = if (masked) "" else location,
                recurrence = rule ?: Recurrence.NONE,
                color = label_color?.toInt()?.takeIf { it != 0 } ?: GoogleEventColors.argbOf(color_id),
                labelId = label_id,
            )
        return GoogleEvent(
            id = id,
            calendar = GoogleCalendarRef(calendar_id, calendar_title, calendar_color.toInt()),
            event = event,
            editable = !masked && writable == 1L && access_role in WRITER_ROLES && can_edit == 1L,
            guests = guests.toInt(),
            occurrence = recurring_id != null,
            seriesRecurrence = rule,
            link = link,
            masked = masked,
            projectReference =
                google_id
                    ?.takeIf { it.isNotBlank() }
                    ?.let { ProjectCalendarEventReference.google(calendar_google_id, it) },
        )
    }
}
