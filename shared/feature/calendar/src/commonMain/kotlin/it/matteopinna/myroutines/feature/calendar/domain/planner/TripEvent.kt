package it.matteopinna.myroutines.feature.calendar.domain.planner

import it.matteopinna.myroutines.feature.calendar.domain.CalendarEvent
import it.matteopinna.myroutines.feature.calendar.domain.EventKind
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone

/** A trip as a calendar event: it keeps its times even if the places change. Null without a known time. */
fun tripEvent(leg: TravelLeg, titles: Map<String, String>, day: LocalDate, zone: TimeZone): CalendarEvent? {
    val depart = leg.departMinute ?: return null
    return CalendarEvent(
        id = "",
        title = "${titles[leg.fromId]} → ${titles[leg.toId]}",
        startDate = day,
        startTime = depart.toTime(),
        endTime = leg.arriveMinute.toTime(),
        kind = EventKind.TRAVEL,
        timeZone = zone,
        location = titles[leg.toId].orEmpty(),
    )
}
