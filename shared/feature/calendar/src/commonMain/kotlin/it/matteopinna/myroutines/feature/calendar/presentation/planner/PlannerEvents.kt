package it.matteopinna.myroutines.feature.calendar.presentation.planner

import it.matteopinna.myroutines.feature.calendar.domain.CalendarEvent
import it.matteopinna.myroutines.feature.calendar.domain.CalendarItem
import it.matteopinna.myroutines.feature.calendar.domain.EventKind
import it.matteopinna.myroutines.feature.calendar.domain.EventOrigin
import it.matteopinna.myroutines.feature.calendar.domain.ItemRef
import it.matteopinna.myroutines.feature.calendar.domain.ItemType
import it.matteopinna.myroutines.feature.calendar.domain.planner.ProposedBlock
import it.matteopinna.myroutines.feature.calendar.domain.planner.toTime
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atTime

internal fun ProposedBlock.toItem(day: LocalDate) =
    CalendarItem(
        key = "proposal-${scored.candidate.id}",
        // A goal block has no task to open: tapping it opens the calendar.
        ref = if (scored.candidate.forGoal) ItemRef.Event("", day) else ItemRef.Task(scored.candidate.id),
        type = ItemType.BLOCK,
        title = scored.candidate.title,
        start = day.atTime(startMinute.toTime()),
        end = day.atTime(endMinute.toTime()),
        allDay = false,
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
