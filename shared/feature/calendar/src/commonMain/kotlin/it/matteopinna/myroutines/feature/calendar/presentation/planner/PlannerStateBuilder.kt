package it.matteopinna.myroutines.feature.calendar.presentation.planner

import it.matteopinna.myroutines.core.routine.RoutinePlanCandidate
import it.matteopinna.myroutines.core.routine.RoutineVariant
import it.matteopinna.myroutines.core.time.today
import it.matteopinna.myroutines.feature.calendar.domain.CalendarEvent
import it.matteopinna.myroutines.feature.calendar.domain.CalendarItem
import it.matteopinna.myroutines.feature.calendar.domain.EventKind
import it.matteopinna.myroutines.feature.calendar.domain.EventOrigin
import it.matteopinna.myroutines.feature.calendar.domain.ItemRef
import it.matteopinna.myroutines.feature.calendar.domain.ItemType
import it.matteopinna.myroutines.feature.calendar.domain.PLAN_BUSY_TYPES
import it.matteopinna.myroutines.feature.calendar.domain.planner.Candidate
import it.matteopinna.myroutines.feature.calendar.domain.planner.DayPlanner
import it.matteopinna.myroutines.feature.calendar.domain.planner.PlannerScoring
import it.matteopinna.myroutines.feature.calendar.domain.planner.ProposedBlock
import it.matteopinna.myroutines.feature.calendar.domain.planner.ProposedMove
import it.matteopinna.myroutines.feature.calendar.domain.planner.Replanner
import it.matteopinna.myroutines.feature.calendar.domain.planner.RoutineVariantAdvisor
import it.matteopinna.myroutines.feature.calendar.domain.planner.ScoreWeights
import it.matteopinna.myroutines.feature.calendar.domain.planner.Scored
import it.matteopinna.myroutines.feature.calendar.domain.planner.UpcomingDay
import it.matteopinna.myroutines.feature.calendar.domain.planner.minuteOfDay
import it.matteopinna.myroutines.feature.calendar.domain.planner.toTime
import it.matteopinna.myroutines.feature.calendar.domain.toItems
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atTime
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Duration.Companion.minutes

internal const val ROUND_MINUTES = 5
private const val MINUTES_PER_DAY = 24 * 60

internal fun buildPlannerState(
    day: LocalDate,
    data: PlannerDayData,
    candidates: List<Candidate>,
    weights: ScoreWeights,
    excludedIds: Set<String>,
    now: LocalDateTime,
    zone: TimeZone,
): PlannerUiState {
    val fromMinute = plannerStartMinute(day, now)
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
    val busy = busyOn(day, eventItems + adjustedOthers)
    val scored =
        candidates
            .filter { it.hasStartedBy(day) && it.id !in scheduledTasks && it.id !in excludedIds }
            .map { PlannerScoring.score(it, day, data.situation, weights) }
    val plan = DayPlanner.plan(data.availability, fromMinute, busy, scored)
    val hasOverride =
        data.routines.any { candidate ->
            val chosen = data.routineVariants[candidate.routineId]
            chosen != null && chosen != candidate.defaultVariant && chosen in candidate.availableVariants
        }
    val overloadForAdvice =
        if (hasOverride) {
            val defaultBusy = busyOn(day, eventItems + data.others)
            val defaultPlan = DayPlanner.plan(data.availability, fromMinute, defaultBusy, scored)
            maxOf(plan.deficitMinutes, defaultPlan.deficitMinutes)
        } else {
            plan.deficitMinutes
        }
    val routineItems =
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
    val byTask = plan.blocks.associateBy { it.scored.candidate.id }
    val proposal = plan.blocks.map { it.toItem(day) }
    val stored = replaceable.mapNotNullTo(mutableSetOf()) { event -> event.blockKey() }
    val proposed =
        plan.blocks.mapTo(
            mutableSetOf(),
        ) { Triple(it.scored.candidate.id, it.startMinute, it.endMinute) }
    return PlannerUiState(
        day = day,
        today = now.date,
        now = now,
        profile = data.profile,
        availability = data.availability,
        situation = data.situation,
        plan = plan,
        ranked = scored.sortedByDescending { it.score }.map { it to byTask[it.candidate.id] },
        excluded = candidates.filter { it.id in excludedIds },
        timeline = (eventItems + adjustedOthers + proposal).sortedWith(compareBy({ !it.allDay }, { it.start })),
        saved = stored == proposed,
        replanning = replanning(day, now.date, plan.left, candidates, data, weights),
        routines = routineItems,
    )
}

private fun adjustRoutineItems(
    others: List<CalendarItem>,
    plannedRoutines: List<RoutinePlanCandidate>,
    overrides: Map<String, RoutineVariant>,
    zone: TimeZone,
): List<CalendarItem> {
    if (overrides.isEmpty() || plannedRoutines.isEmpty()) return others
    val byId = plannedRoutines.associateBy { it.routineId }
    return others.map { item ->
        val ref = item.ref
        if (ref !is ItemRef.Routine || item.allDay) return@map item
        val routine = byId[ref.id] ?: return@map item
        val chosen = overrides[ref.id]?.takeIf { it in routine.availableVariants } ?: return@map item
        if (chosen == routine.defaultVariant) return@map item
        val minutes = routine.minutesFor(chosen)?.takeIf { it > 0 } ?: return@map item
        item.copy(
            end =
                item.start
                    .toInstant(zone)
                    .plus(minutes.minutes)
                    .toLocalDateTime(zone),
        )
    }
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
    items.filter { !it.allDay && it.type in PLAN_BUSY_TYPES && it.touches(day) }.map { it.minutesOn(day) }

/** Today the plan starts from now, rounded up; a past day has nothing left to plan. */
internal fun plannerStartMinute(day: LocalDate, now: LocalDateTime): Int =
    when {
        day < now.date -> MINUTES_PER_DAY
        day > now.date -> 0
        else -> (now.hour * 60 + now.minute + ROUND_MINUTES - 1) / ROUND_MINUTES * ROUND_MINUTES
    }

/** The candidate a block was made for: its task, or its goal (step 9d). */
private fun CalendarEvent.blockOwner(): String? = taskId ?: goalId?.let(Candidate::goalCandidateId)

private fun CalendarEvent.blockKey(): Triple<String, Int, Int>? {
    val task = blockOwner() ?: return null
    val start = startTime ?: return null
    val end = endTime ?: return null
    return Triple(task, start.minuteOfDay(), end.minuteOfDay())
}

private fun ProposedBlock.toItem(day: LocalDate) =
    CalendarItem(
        key = "proposal-${scored.candidate.id}",
        // A goal block has no task to open: tapping it opens the calendar.
        ref = if (scored.candidate.forGoal) ItemRef.Event("", day) else ItemRef.Task(scored.candidate.id),
        type = ItemType.BLOCK,
        title = scored.candidate.title,
        start = day.atTime(startMinute.toTime()),
        end = day.atTime(endMinute.toTime()),
        allDay = false,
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
