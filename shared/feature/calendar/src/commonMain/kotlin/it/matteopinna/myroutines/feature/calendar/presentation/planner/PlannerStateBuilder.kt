package it.matteopinna.myroutines.feature.calendar.presentation.planner

import it.matteopinna.myroutines.core.routine.RoutinePlanCandidate
import it.matteopinna.myroutines.core.routine.RoutineVariant
import it.matteopinna.myroutines.core.time.MINUTES_PER_DAY
import it.matteopinna.myroutines.core.time.minuteOfDay
import it.matteopinna.myroutines.core.time.today
import it.matteopinna.myroutines.feature.calendar.domain.CalendarEvent
import it.matteopinna.myroutines.feature.calendar.domain.CalendarItem
import it.matteopinna.myroutines.feature.calendar.domain.EventKind
import it.matteopinna.myroutines.feature.calendar.domain.EventOrigin
import it.matteopinna.myroutines.feature.calendar.domain.ItemRef
import it.matteopinna.myroutines.feature.calendar.domain.ScheduledTask
import it.matteopinna.myroutines.feature.calendar.domain.overEvents
import it.matteopinna.myroutines.feature.calendar.domain.planner.Candidate
import it.matteopinna.myroutines.feature.calendar.domain.planner.DayPlan
import it.matteopinna.myroutines.feature.calendar.domain.planner.DayPlanner
import it.matteopinna.myroutines.feature.calendar.domain.planner.DayRoom
import it.matteopinna.myroutines.feature.calendar.domain.planner.PlacedTask
import it.matteopinna.myroutines.feature.calendar.domain.planner.PlannerScoring
import it.matteopinna.myroutines.feature.calendar.domain.planner.ProposedMove
import it.matteopinna.myroutines.feature.calendar.domain.planner.Replanner
import it.matteopinna.myroutines.feature.calendar.domain.planner.RoutineVariantAdvisor
import it.matteopinna.myroutines.feature.calendar.domain.planner.ScoreWeights
import it.matteopinna.myroutines.feature.calendar.domain.planner.Scored
import it.matteopinna.myroutines.feature.calendar.domain.planner.UpcomingDay
import it.matteopinna.myroutines.feature.calendar.domain.planner.arranged
import it.matteopinna.myroutines.feature.calendar.domain.planner.inShownOrder
import it.matteopinna.myroutines.feature.calendar.domain.planner.placeAnchors
import it.matteopinna.myroutines.feature.calendar.domain.planner.suggestMoves
import it.matteopinna.myroutines.feature.calendar.domain.toItems
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Duration.Companion.minutes

internal const val ROUND_MINUTES = 5

internal fun buildPlannerState(
    day: LocalDate,
    data: PlannerDayData,
    candidates: List<Candidate>,
    weights: ScoreWeights,
    excludedIds: Set<String>,
    now: LocalDateTime,
    zone: TimeZone,
): PlannerUiState {
    val fromMinute = maxOf(plannerStartMinute(day, now), data.situation.wakeMinute ?: 0)
    // The Planner's own future blocks are what the proposal replaces: they neither take time nor hide tasks.
    val replaceable =
        data.events.filter { event ->
            event.origin == EventOrigin.PLANNER && event.startDate == day &&
                (event.startTime?.minuteOfDay() ?: 0) >= fromMinute
        }
    val replaceableIds = replaceable.mapTo(mutableSetOf()) { it.id }
    val kept = data.events.filter { it.id !in replaceableIds }
    val eventItems = kept.flatMap { it.toItems(day, day, zone) }
    val scheduledTasks =
        kept
            .filter { it.kind == EventKind.BLOCK }
            .mapNotNullTo(mutableSetOf()) { it.blockOwner() }
    val adjustedOthers = adjustRoutineItems(data.others, data.routines, data.routineVariants, zone)
    val fixed = eventItems + adjustedOthers
    val busy = busyOn(day, fixed) + data.blocked + data.rest?.ranges().orEmpty()
    val taken = scheduledTasks + data.placedElsewhere + excludedIds
    val scored =
        candidates
            // A day the user chose is never changed: the task is proposed a time on that day only (ADR 0046).
            .filter { (it.plannedDate == null || it.plannedDate == day) && it.hasStartedBy(day) && it.id !in taken }
            .map { PlannerScoring.score(it, day, data.situation, weights) }
            .arranged(data.order)
    val anchors = fixed.placeAnchors(day)
    val trips = data.trips
    val start = data.situation.startPlaceId
    val taskPlaces = trips.placesOf(data.scheduled)
    val route = trips.routeOf(day, fixed, start, taskPlaces)
    // A moved task is no longer where it was: the suggestions look at the route without the blocks proposed now.
    val before = route.copy()
    val plan = DayPlanner.plan(data.availability, fromMinute, busy, scored, anchors, day, route)
    val hasOverride =
        data.routines.any { candidate ->
            val chosen = data.routineVariants[candidate.routineId]
            chosen != null && chosen != candidate.defaultVariant && chosen in candidate.availableVariants
        }
    val overloadForAdvice =
        if (hasOverride) {
            val defaultBusy = busyOn(day, eventItems + data.others) + data.blocked + data.rest?.ranges().orEmpty()
            val defaultRoute = trips.routeOf(day, eventItems + data.others, start, taskPlaces)
            val defaultPlan =
                DayPlanner.plan(data.availability, fromMinute, defaultBusy, scored, anchors, day, defaultRoute)
            maxOf(plan.deficitMinutes, defaultPlan.deficitMinutes)
        } else {
            plan.deficitMinutes
        }
    val routineItems = routineItemsFor(data, plan, overloadForAdvice)
    val placed = placedTasks(day, fixed, data.scheduled)
    val room = DayRoom(day, data.availability, fromMinute, busy, anchors, plan, before, taskPlaces)
    val byTask = plan.blocks.associateBy { it.scored.candidate.id }
    val proposal = plan.blocks.map { it.toItem(day) }
    return PlannerUiState(
        day = day,
        today = now.date,
        now = now,
        profile = data.profile,
        availability = data.availability,
        situation = data.situation,
        plan = plan,
        ranked = scored.inShownOrder().map { it to byTask[it.candidate.id] },
        reordered = scored.any { it.rank != null },
        excluded = candidates.filter { it.id in excludedIds },
        timeline = (trips.located(fixed, taskPlaces) + proposal).sortedWith(compareBy({ !it.allDay }, { it.start })),
        saved = plan.isStoredAs(replaceable),
        replanning = replanning(day, now.date, plan.left, candidates, data, weights),
        routines = routineItems,
        early = earlyFor(day, candidates),
        blocked = data.blocked,
        rest = data.rest,
        hoursChosen = data.hoursChosen,
        blockedNames = data.blockedNames,
        moves = if (day < now.date) emptyList() else suggestMoves(room, placed),
        late = if (day < now.date) emptyList() else lateTasks(day, plan, kept, candidates, data.scheduled),
        tripAlerts =
            trips.alertsOf(day, fixed, start, taskPlaces, fromMinute, data.blocked + data.rest?.ranges().orEmpty()),
    )
}

/** The tasks with a time on [day], each told whether the user put it over an event. */
private fun placedTasks(day: LocalDate, fixed: List<CalendarItem>, scheduled: List<ScheduledTask>): List<PlacedTask> {
    val onEvents = overEvents(fixed.filter { it.touches(day) }, day)
    return fixed.mapNotNull { item ->
        val id = (item.ref as? ItemRef.Task)?.id?.takeIf { !item.allDay && item.touches(day) }
        scheduled.firstOrNull { it.id == id }?.let { PlacedTask(it, item.minutesOn(day), item.key in onEvents) }
    }
}

private fun routineItemsFor(data: PlannerDayData, plan: DayPlan, overloadForAdvice: Int): List<PlannerRoutineItem> =
    data.routines.map { candidate ->
        val chosen =
            data.routineVariants[candidate.routineId]?.takeIf { it in candidate.availableVariants }
                ?: candidate.defaultVariant
        val advice =
            RoutineVariantAdvisor.advise(
                routine = candidate,
                profile = data.profile,
                situation = data.situation,
                overloadMinutes = overloadForAdvice,
                freeMinutes = plan.freeMinutes,
            )
        PlannerRoutineItem(
            advice = advice,
            selectedVariant = chosen,
            isOverride = chosen != candidate.defaultVariant,
        )
    }

/** Planned later and doable early, or meant for [day] and now planned for another one. */
private fun earlyFor(day: LocalDate, candidates: List<Candidate>): List<Candidate> =
    candidates.filter {
        val planned = it.plannedDate ?: return@filter false
        planned != day && it.hasStartedBy(day) && ((it.canAnticipate && planned > day) || it.preferredDate == day)
    }

private fun replanning(
    day: LocalDate,
    today: LocalDate,
    left: List<Scored>,
    candidates: List<Candidate>,
    data: PlannerDayData,
    weights: ScoreWeights,
): List<ProposedMove> {
    val late = left.filter(Replanner::isLate)
    if (day < today || late.isEmpty()) return emptyList()
    val days =
        data.upcomingBusy.map { (date, busy) ->
            val own = candidates.filter { (it.plannedDate == date || it.dueDate == date) && it.hasStartedBy(date) }
            UpcomingDay(date, busy, own)
        }
    return Replanner.spread(late, days.sortedBy { it.day }, data.availability, weights)
}

internal fun busyOn(day: LocalDate, items: List<CalendarItem>): List<IntRange> =
    items.filter { it.takesPlanTime && it.touches(day) }.map { it.minutesOn(day) }

/** Today the plan starts from now, rounded up; a past day has nothing left to plan. */
internal fun plannerStartMinute(day: LocalDate, now: LocalDateTime): Int =
    when {
        day < now.date -> MINUTES_PER_DAY
        day > now.date -> 0
        else -> (now.time.minuteOfDay() + ROUND_MINUTES - 1) / ROUND_MINUTES * ROUND_MINUTES
    }

/** The candidate a block was made for: its task, or its goal (step 9d). */
internal fun CalendarEvent.blockOwner(): String? = taskId ?: goalId?.let(Candidate::goalCandidateId)
