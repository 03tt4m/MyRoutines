package it.matteopinna.myroutines.feature.calendar.presentation.planner

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import it.matteopinna.myroutines.core.error.AppError
import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.core.goals.GoalSignals
import it.matteopinna.myroutines.core.routine.RoutinePlanCandidate
import it.matteopinna.myroutines.core.routine.RoutineSignals
import it.matteopinna.myroutines.core.routine.RoutineVariant
import it.matteopinna.myroutines.core.rule.RuleContext
import it.matteopinna.myroutines.core.time.today
import it.matteopinna.myroutines.designsystem.component.MessageQueue
import it.matteopinna.myroutines.designsystem.component.UserMessage
import it.matteopinna.myroutines.feature.calendar.domain.CalendarEvent
import it.matteopinna.myroutines.feature.calendar.domain.CalendarFeed
import it.matteopinna.myroutines.feature.calendar.domain.CalendarItem
import it.matteopinna.myroutines.feature.calendar.domain.EventDays
import it.matteopinna.myroutines.feature.calendar.domain.EventKind
import it.matteopinna.myroutines.feature.calendar.domain.EventOrigin
import it.matteopinna.myroutines.feature.calendar.domain.EventRepository
import it.matteopinna.myroutines.feature.calendar.domain.GoogleEventRepository
import it.matteopinna.myroutines.feature.calendar.domain.ItemRef
import it.matteopinna.myroutines.feature.calendar.domain.ItemType
import it.matteopinna.myroutines.feature.calendar.domain.PLAN_BUSY_TYPES
import it.matteopinna.myroutines.feature.calendar.domain.PlannerSource
import it.matteopinna.myroutines.feature.calendar.domain.planner.Availability
import it.matteopinna.myroutines.feature.calendar.domain.planner.Candidate
import it.matteopinna.myroutines.feature.calendar.domain.planner.DayPlan
import it.matteopinna.myroutines.feature.calendar.domain.planner.DayPlanner
import it.matteopinna.myroutines.feature.calendar.domain.planner.DayProfile
import it.matteopinna.myroutines.feature.calendar.domain.planner.DaySituation
import it.matteopinna.myroutines.feature.calendar.domain.planner.PlannerContextFactory
import it.matteopinna.myroutines.feature.calendar.domain.planner.PlannerScoring
import it.matteopinna.myroutines.feature.calendar.domain.planner.ProposedBlock
import it.matteopinna.myroutines.feature.calendar.domain.planner.ProposedMove
import it.matteopinna.myroutines.feature.calendar.domain.planner.Replanner
import it.matteopinna.myroutines.feature.calendar.domain.planner.RoutineVariantAdvice
import it.matteopinna.myroutines.feature.calendar.domain.planner.RoutineVariantAdvisor
import it.matteopinna.myroutines.feature.calendar.domain.planner.ScoreWeights
import it.matteopinna.myroutines.feature.calendar.domain.planner.Scored
import it.matteopinna.myroutines.feature.calendar.domain.planner.UpcomingDay
import it.matteopinna.myroutines.feature.calendar.domain.planner.minuteOfDay
import it.matteopinna.myroutines.feature.calendar.domain.planner.toTime
import it.matteopinna.myroutines.feature.calendar.domain.toItems
import it.matteopinna.myroutines.feature.calendar.presentation.EventMover
import it.matteopinna.myroutines.feature.calendar.resources.Res
import it.matteopinna.myroutines.feature.calendar.resources.planner_replan_done
import it.matteopinna.myroutines.feature.calendar.resources.planner_routine_already_running
import it.matteopinna.myroutines.feature.calendar.resources.planner_saved
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atTime
import kotlinx.datetime.plus
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock
import kotlin.time.Duration.Companion.minutes

private const val STOP_TIMEOUT_MS = 5_000L
private const val TICK_MS = 30_000L
private const val MINUTES_PER_DAY = 24 * 60
private const val ROUND_MINUTES = 5

data class PlannerRoutineItem(
    val advice: RoutineVariantAdvice,
    val selectedVariant: RoutineVariant,
    val isOverride: Boolean,
) {
    val effectiveMinutes: Int? get() = advice.routine.minutesFor(selectedVariant)
}

data class PlannerUiState(
    val day: LocalDate,
    val today: LocalDate,
    val now: LocalDateTime,
    val profile: DayProfile,
    val availability: Availability,
    /** Energy and places the user gave for the day (spec §7 inputs). */
    val situation: DaySituation = DaySituation.NONE,
    val plan: DayPlan,
    /** Every candidate with its score, best first, and where the plan puts it. */
    val ranked: List<Pair<Scored, ProposedBlock?>>,
    val excluded: List<Candidate>,
    val timeline: List<CalendarItem>,
    /** The proposal is already in the calendar. */
    val saved: Boolean,
    /** Late tasks that do not fit this day, and the next day with room for each (spec §3 Overdue). */
    val replanning: List<ProposedMove> = emptyList(),
    /** Planned or active routines on this day with variant recommendations (spec §4, §7). */
    val routines: List<PlannerRoutineItem> = emptyList(),
) {
    val canPlan: Boolean get() = day >= today
}

private data class DayData(
    val events: List<CalendarEvent>,
    val others: List<CalendarItem>,
    val profile: DayProfile,
    val availability: Availability,
    val situation: DaySituation,
    /** Busy minutes of each of the next [Replanner.DAYS_AHEAD] days, for the replanning proposal. */
    val upcomingBusy: Map<LocalDate, List<IntRange>>,
    val routines: List<RoutinePlanCandidate>,
    val routineVariants: Map<String, RoutineVariant>,
)

/**
 * Daily Planner (spec §7): proposes a realistic plan from tasks, commitments and availability, explains
 * every choice and writes it to the calendar only when the user applies it.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class PlannerViewModel(
    private val events: EventRepository,
    feed: CalendarFeed,
    private val google: GoogleEventRepository,
    private val source: PlannerSource,
    private val clock: Clock,
    goals: GoalSignals,
    private val routines: RoutineSignals,
) : ViewModel() {
    private val queue = MessageQueue()
    val messages = queue.messages
    private val mover = EventMover(events, google, feed, source, queue, viewModelScope)
    private val day = MutableStateFlow(clock.today())
    private val excluded = MutableStateFlow<Set<String>>(emptySet())
    private val replanDismissed = MutableStateFlow(false)
    private val zone: TimeZone get() = TimeZone.currentSystemDefault()

    private val now: Flow<LocalDateTime> =
        flow {
            while (true) {
                emit(clock.now().toLocalDateTime(zone))
                delay(TICK_MS)
            }
        }.distinctUntilChanged { old, new ->
            old.hour == new.hour &&
                old.minute / ROUND_MINUTES == new.minute / ROUND_MINUTES
        }

    private val dayData: Flow<DayData> =
        day.flatMapLatest { selected ->
            val profileAndAvailability =
                source.observeProfile(selected).flatMapLatest { profile ->
                    source.observeAvailability(profile).map { profile to it }
                }
            val setup =
                combine(
                    profileAndAvailability,
                    source.observeSituation(selected),
                    EventDays.observe(events, google, selected, selected, zone),
                ) { profileAvail, situation, eventDays ->
                    Triple(profileAvail, situation, eventDays)
                }.flatMapLatest { (profileAvail, situation, eventDays) ->
                    val context =
                        PlannerContextFactory.build(
                            now = clock.now().toLocalDateTime(zone).time,
                            today = selected,
                            profile = profileAvail.first.name,
                            energy = situation.energy,
                            places = situation.contexts.map { it.name }.toSet(),
                            calendarDays = eventDays,
                        )
                    combine(
                        routines.observePlannedOn(selected, context),
                        source.observeRoutineVariants(selected),
                    ) { plannedRoutines, chosenVariants ->
                        SetupData(profileAvail.first, profileAvail.second, situation, plannedRoutines, chosenVariants)
                    }
                }
            val from = selected.plus(1, DateTimeUnit.DAY)
            val to = selected.plus(Replanner.DAYS_AHEAD, DateTimeUnit.DAY)
            val upcoming =
                combine(events.observeBetween(from, to), feed.observe(from, to, zone)) { list, others ->
                    (1..Replanner.DAYS_AHEAD).associate { offset ->
                        val day = selected.plus(offset, DateTimeUnit.DAY)
                        day to busyOn(day, list.flatMap { it.toItems(day, day, zone) } + others)
                    }
                }
            combine(
                events.observeBetween(selected, selected),
                feed.observe(selected, selected, zone),
                setup,
                upcoming,
            ) { list, others, daySetup, busy ->
                DayData(
                    events = list,
                    others = others,
                    profile = daySetup.profile,
                    availability = daySetup.availability,
                    situation = daySetup.situation,
                    upcomingBusy = busy,
                    routines = daySetup.routines,
                    routineVariants = daySetup.routineVariants,
                )
            }
        }

    private val candidates: Flow<List<Candidate>> =
        combine(
            source.observeCandidates(),
            goals.observeTaskPushes(),
            goals.observeGoalsNeedingTime(),
        ) { list, pushes, needingTime ->
            list.map { candidate -> pushes[candidate.id]?.let { candidate.copy(goal = it) } ?: candidate } +
                needingTime.map(Candidate::forGoal)
        }

    private val weights: Flow<ScoreWeights> = source.observeWeights()

    private data class BuildParams(
        val day: LocalDate,
        val data: DayData,
        val candidates: List<Candidate>,
        val excludedIds: Set<String>,
        val now: LocalDateTime,
    )

    val state: StateFlow<PlannerUiState?> =
        combine(
            combine(day, dayData, candidates, excluded, now) { selected, data, candidates, off, time ->
                BuildParams(selected, data, candidates, off, time)
            },
            weights,
        ) { params, weights ->
            build(params.day, params.data, params.candidates, weights, params.excludedIds, params.now)
        }.combine(
            replanDismissed,
        ) { state, dismissed -> if (dismissed) state.copy(replanning = emptyList()) else state }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), null)

    /**
     * Whether to put today's proposal in front of the user (spec §7): switched on, not answered yet
     * today, looking at today, and with something to add to the calendar.
     */
    val shouldProposeMorningPlan: StateFlow<Boolean> =
        combine(
            source.observeProposeEveryMorning(),
            source.observeLastProposeDate(),
            state,
        ) { enabled, answeredOn, current ->
            enabled && current != null && current.day == current.today && answeredOn != current.today &&
                current.plan.blocks.isNotEmpty() && !current.saved
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), false)

    private fun build(
        day: LocalDate,
        data: DayData,
        candidates: List<Candidate>,
        weights: ScoreWeights,
        excludedIds: Set<String>,
        now: LocalDateTime,
    ): PlannerUiState {
        val zone = zone
        val fromMinute = startMinute(day, now)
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
                .filter { it.id !in scheduledTasks && it.id !in excludedIds }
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
        data: DayData,
        weights: ScoreWeights,
    ): List<ProposedMove> {
        val late = left.filter(Replanner::isLate)
        if (day < today || late.isEmpty()) return emptyList()
        val days =
            data.upcomingBusy.map { (date, busy) ->
                UpcomingDay(date, busy, candidates.filter { it.plannedDate == date || it.dueDate == date })
            }
        return Replanner.spread(late, days.sortedBy { it.day }, data.availability, weights)
    }

    private fun busyOn(day: LocalDate, items: List<CalendarItem>): List<IntRange> =
        items.filter { !it.allDay && it.type in PLAN_BUSY_TYPES && it.touches(day) }.map { it.minutesOn(day) }

    /** Today the plan starts from now, rounded up; a past day has nothing left to plan. */
    private fun startMinute(day: LocalDate, now: LocalDateTime): Int =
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

    /** Drag, keyboard or screen-reader move of a stored event or block (proposals are not stored yet). */
    fun moveItem(item: CalendarItem, days: Int, minutes: Int) = mover.move(item, days, minutes)

    fun shiftDay(days: Int) {
        day.value = day.value.plus(days, DateTimeUnit.DAY)
        excluded.value = emptySet()
        replanDismissed.value = false
    }

    fun goToday() {
        day.value = clock.today()
        excluded.value = emptySet()
        replanDismissed.value = false
    }

    /** Hides the replanning proposal until the day changes. */
    fun dismissReplanning() {
        replanDismissed.value = true
    }

    /** Moves the late tasks that have a day in the proposal; the others stay where they are. */
    fun applyReplanning() {
        val moves =
            state.value
                ?.replanning
                .orEmpty()
                .mapNotNull { move -> move.day?.let { move.candidate.id to it } }
                .toMap()
        if (moves.isEmpty()) return
        viewModelScope.launch {
            val outcome = source.reschedule(moves)
            if (outcome is Outcome.Success) {
                queue.send(
                    UserMessage(Res.string.planner_replan_done),
                )
            } else {
                queue.reportFailure(outcome)
            }
        }
    }

    fun setProfile(profile: DayProfile) {
        val current = day.value
        viewModelScope.launch { source.setProfile(current, profile) }
    }

    fun setSituation(situation: DaySituation) {
        val current = day.value
        viewModelScope.launch { source.setSituation(current, situation) }
    }

    fun saveAvailability(profile: DayProfile, availability: Availability) {
        if (!availability.isValid()) return
        viewModelScope.launch { source.setAvailability(profile, availability) }
    }

    fun selectRoutineVariant(routineId: String, variant: RoutineVariant) {
        val currentDay = day.value
        val defaultVariant =
            state.value
                ?.routines
                ?.firstOrNull {
                    it.advice.routine.routineId == routineId
                }?.advice
                ?.routine
                ?.defaultVariant
        val value = if (variant == defaultVariant) null else variant
        viewModelScope.launch { source.setRoutineVariant(currentDay, routineId, value) }
    }

    fun startRoutine(routineId: String, variant: RoutineVariant, onStarted: (String) -> Unit) {
        viewModelScope.launch {
            when (val outcome = routines.start(routineId, variant)) {
                is Outcome.Success -> {
                    onStarted(outcome.value)
                }

                is Outcome.Failure -> {
                    if (outcome.error is AppError.Conflict) {
                        queue.send(UserMessage(Res.string.planner_routine_already_running))
                    } else {
                        queue.reportFailure(outcome)
                    }
                }
            }
        }
    }

    /** Leaves a task out of today's plan, or brings it back. Only for this session. */
    fun toggleExcluded(taskId: String) {
        excluded.value = if (taskId in excluded.value) excluded.value - taskId else excluded.value + taskId
    }

    /** Writes the proposal to the calendar, replacing the Planner's earlier blocks from now on. */
    fun apply() = writePlan()

    /** Applies the morning proposal; it counts as answered only once the blocks are stored. */
    fun applyMorningProposal() = writePlan { source.setLastProposeDate(it) }

    /** Hides the morning proposal until tomorrow. */
    fun dismissMorningProposal() {
        val today = state.value?.today ?: return
        viewModelScope.launch { source.setLastProposeDate(today) }
    }

    private fun writePlan(onStored: suspend (LocalDate) -> Unit = {}) {
        val current = state.value ?: return
        if (!current.canPlan) return
        val zone = zone
        val blocks =
            current.plan.blocks.map {
                CalendarEvent(
                    id = "",
                    title = it.scored.candidate.title,
                    startDate = current.day,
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
        viewModelScope.launch {
            val outcome = events.replacePlannerBlocks(current.day, startMinute(current.day, current.now), blocks)
            if (outcome is Outcome.Success) {
                onStored(current.today)
                queue.send(
                    UserMessage(Res.string.planner_saved),
                )
            } else {
                queue.reportFailure(outcome)
            }
        }
    }
}

private data class SetupData(
    val profile: DayProfile,
    val availability: Availability,
    val situation: DaySituation,
    val routines: List<RoutinePlanCandidate>,
    val routineVariants: Map<String, RoutineVariant>,
)
