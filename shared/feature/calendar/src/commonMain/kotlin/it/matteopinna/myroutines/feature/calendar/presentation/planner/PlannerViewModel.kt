package it.matteopinna.myroutines.feature.calendar.presentation.planner

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import it.matteopinna.myroutines.core.error.AppError
import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.core.goals.GoalSignals
import it.matteopinna.myroutines.core.routine.RoutineSignals
import it.matteopinna.myroutines.core.routine.RoutineVariant
import it.matteopinna.myroutines.core.time.ZoneProvider
import it.matteopinna.myroutines.core.time.today
import it.matteopinna.myroutines.designsystem.component.MessageQueue
import it.matteopinna.myroutines.designsystem.component.UserMessage
import it.matteopinna.myroutines.feature.calendar.domain.CalendarFeed
import it.matteopinna.myroutines.feature.calendar.domain.CalendarItem
import it.matteopinna.myroutines.feature.calendar.domain.EventRepository
import it.matteopinna.myroutines.feature.calendar.domain.GoogleEventRepository
import it.matteopinna.myroutines.feature.calendar.domain.PlannerSource
import it.matteopinna.myroutines.feature.calendar.domain.planner.Availability
import it.matteopinna.myroutines.feature.calendar.domain.planner.Candidate
import it.matteopinna.myroutines.feature.calendar.domain.planner.DayProfile
import it.matteopinna.myroutines.feature.calendar.domain.planner.DaySituation
import it.matteopinna.myroutines.feature.calendar.domain.planner.ScoreWeights
import it.matteopinna.myroutines.feature.calendar.presentation.EventMover
import it.matteopinna.myroutines.feature.calendar.resources.Res
import it.matteopinna.myroutines.feature.calendar.resources.planner_replan_done
import it.matteopinna.myroutines.feature.calendar.resources.planner_routine_already_running
import it.matteopinna.myroutines.feature.calendar.resources.planner_saved
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.plus
import kotlin.time.Clock

private const val STOP_TIMEOUT_MS = 5_000L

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
    private val zones: ZoneProvider,
    goals: GoalSignals,
    private val routines: RoutineSignals,
) : ViewModel() {
    private val queue = MessageQueue()
    val messages = queue.messages
    private val mover = EventMover(events, google, feed, source, zones, queue, viewModelScope)
    private val day = MutableStateFlow(clock.today(zones.current()))
    private val excluded = MutableStateFlow<Set<String>>(emptySet())
    private val replanDismissed = MutableStateFlow(false)
    private val zone: TimeZone get() = zones.current()

    private val inputs = PlannerInputs(events, feed, google, source, clock, zones, goals, routines)

    private val weights: Flow<ScoreWeights> = source.observeWeights()

    private data class BuildParams(
        val day: LocalDate,
        val data: PlannerDayData,
        val candidates: List<Candidate>,
        val excludedIds: Set<String>,
        val now: LocalDateTime,
    )

    val state: StateFlow<PlannerUiState?> =
        combine(
            combine(
                day,
                inputs.dayData(day),
                inputs.candidates,
                excluded,
                inputs.now,
            ) { selected, data, candidates, off, time ->
                BuildParams(selected, data, candidates, off, time)
            },
            weights,
        ) { params, weights ->
            buildPlannerState(
                params.day,
                params.data,
                params.candidates,
                weights,
                params.excludedIds,
                params.now,
                zone,
            )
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

    /** Drag, keyboard or screen-reader move of a stored event or block (proposals are not stored yet). */
    fun moveItem(item: CalendarItem, days: Int, minutes: Int) = mover.move(item, days, minutes)

    fun shiftDay(days: Int) {
        day.value = day.value.plus(days, DateTimeUnit.DAY)
        excluded.value = emptySet()
        replanDismissed.value = false
    }

    fun goToday() {
        day.value = clock.today(zones.current())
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
        val blocks = current.toPlannerEvents(zone)
        viewModelScope.launch {
            val outcome = events.replacePlannerBlocks(current.day, plannerStartMinute(current.day, current.now), blocks)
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
