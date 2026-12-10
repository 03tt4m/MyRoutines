package it.matteopinna.myroutines.feature.calendar.presentation.planner

import it.matteopinna.myroutines.feature.calendar.domain.CalendarEvent
import it.matteopinna.myroutines.feature.calendar.domain.CalendarItem
import it.matteopinna.myroutines.feature.calendar.domain.EventKind
import it.matteopinna.myroutines.feature.calendar.domain.EventOrigin
import it.matteopinna.myroutines.feature.calendar.domain.EventRepository
import it.matteopinna.myroutines.feature.calendar.domain.ItemRef
import it.matteopinna.myroutines.feature.calendar.domain.ItemType
import it.matteopinna.myroutines.feature.calendar.domain.planner.ProposedBlock
import it.matteopinna.myroutines.feature.calendar.domain.planner.TravelLeg
import it.matteopinna.myroutines.feature.calendar.domain.planner.toTime
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atTime

/** In front of the title of what ends after its hard deadline. */
internal const val LATE_MARK = "⚠"

internal fun ProposedBlock.toItem(day: LocalDate) =
    CalendarItem(
        key = "proposal-${scored.candidate.id}",
        // A goal block has no task to open: tapping it opens the calendar.
        ref = if (scored.candidate.forGoal) ItemRef.Event("", day) else ItemRef.Task(scored.candidate.id),
        type = ItemType.BLOCK,
        title = if (late) "$LATE_MARK ${scored.candidate.title}" else scored.candidate.title,
        start = day.atTime(startMinute.toTime()),
        end = day.atTime(endMinute.toTime()),
        allDay = false,
        location = scored.candidate.placeTitle.orEmpty(),
        proposed = true,
    )

/** The proposal as the calendar blocks that get stored. */
internal fun PlannerUiState.toPlannerEvents(zone: TimeZone): List<CalendarEvent> =
    plan.blocks.map {
        CalendarEvent(
            id = "",
            title = it.scored.candidate.title,
            startDate = day,
            startTime = it.startMinute.toTime(),
            endTime = it.endMinute.toTime(),
            kind = EventKind.BLOCK,
            timeZone = zone,
            taskId = if (it.scored.candidate.forGoal) null else it.scored.candidate.id,
            goalId =
                if (it.scored.candidate.forGoal) {
                    it.scored.candidate.goal
                        ?.goalId
                } else {
                    null
                },
            origin = EventOrigin.PLANNER,
        )
    }

/** The trips the user confirmed, as calendar events: they keep their times even if the places change. */
internal suspend fun EventRepository.saveTrips(
    legs: List<TravelLeg>,
    titles: Map<String, String>,
    day: LocalDate,
    zone: TimeZone,
) = legs.forEach { leg ->
    val depart = leg.departMinute ?: return@forEach
    save(
        CalendarEvent(
            id = "",
            title = "${titles[leg.fromId]} → ${titles[leg.toId]}",
            startDate = day,
            startTime = depart.toTime(),
            endTime = leg.arriveMinute.toTime(),
            kind = EventKind.TRAVEL,
            timeZone = zone,
            location = titles[leg.toId].orEmpty(),
        ),
    )
}

private const val MINUTES_PER_HOUR = 60

/** "7:30" as a minute of the day; null while it is not a time. */
internal fun parseWake(text: String): Int? {
    val match = Regex("""([01]?\d|2[0-3])[:.]([0-5]\d)""").matchEntire(text.trim()) ?: return null
    val (hour, minute) = match.destructured
    return hour.toInt() * MINUTES_PER_HOUR + minute.toInt()
}
