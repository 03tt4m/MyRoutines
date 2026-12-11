package it.matteopinna.myroutines.feature.calendar.presentation.planner

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.core.goals.GoalSignals
import it.matteopinna.myroutines.core.routine.RoutineSignals
import it.matteopinna.myroutines.core.routine.RoutineVariant
import it.matteopinna.myroutines.core.task.TaskSeries
import it.matteopinna.myroutines.core.time.ZoneProvider
import it.matteopinna.myroutines.core.time.today
import it.matteopinna.myroutines.database.PlaceRepository
import it.matteopinna.myroutines.designsystem.component.MessageQueue
import it.matteopinna.myroutines.designsystem.component.UserMessage
import it.matteopinna.myroutines.feature.calendar.data.AutoTrips
import it.matteopinna.myroutines.feature.calendar.domain.CalendarFeed
import it.matteopinna.myroutines.feature.calendar.domain.CalendarItem
import it.matteopinna.myroutines.feature.calendar.domain.EventRepository
import it.matteopinna.myroutines.feature.calendar.domain.GoogleEventRepository
import it.matteopinna.myroutines.feature.calendar.domain.PlannerSource
import it.matteopinna.myroutines.feature.calendar.domain.QuickTasks
import it.matteopinna.myroutines.feature.calendar.domain.ScheduledTask
import it.matteopinna.myroutines.feature.calendar.domain.planner.BlockedScope
import it.matteopinna.myroutines.feature.calendar.domain.planner.ScoreWeights
import it.matteopinna.myroutines.feature.calendar.domain.planner.WaitingTask
import it.matteopinna.myroutines.feature.calendar.presentation.EventMover
import it.matteopinna.myroutines.feature.calendar.presentation.EventResizer
import it.matteopinna.myroutines.feature.calendar.presentation.SeriesChanges
import it.matteopinna.myroutines.feature.calendar.resources.Res
import it.matteopinna.myroutines.feature.calendar.resources.planner_refreshed
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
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
    quickTasks: QuickTasks? = null,
    places: PlaceRepository? = null,
    taskSeries: TaskSeries? = null,
    autoTrips: AutoTrips? = null,
) : ViewModel() {
    private val queue = MessageQueue()
    val messages = queue.messages
    internal val series = SeriesChanges(events, google, quickTasks, taskSeries, queue, viewModelScope)
    private val mover =
        EventMover(events, google, feed, source, zones, queue, viewModelScope, series, quickTasks)
    private val resizer = EventResizer(events, google, quickTasks, queue, viewModelScope, series)
    private val day = MutableStateFlow(clock.today(zones.current()))
    private val excluded = MutableStateFlow<Set<String>>(emptySet())
    private val replanDismissed = MutableStateFlow(false)
    private val revision = MutableStateFlow(0)
    private val zone: TimeZone get() = zones.current()
    private val inputs = PlannerInputs(events, feed, google, source, clock, zones, goals, routines, places)
    private val weights: Flow<ScoreWeights> = source.observeWeights()

    // Asking again reads everything anew, the clock included.
    val state: StateFlow<PlannerUiState?> =
        revision
            .flatMapLatest { asked -> built().map { it.copy(revision = asked) } }
            .combine(
                replanDismissed,
            ) { state, dismissed -> if (dismissed) state.copy(replanning = emptyList()) else state }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), null)

    private fun built(): Flow<PlannerUiState> =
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
        }

    /** Works the plan out again, as after any change, and brings back what was put aside. */
    fun refresh() {
        replanDismissed.value = false
        revision.value++
        queue.send(UserMessage(Res.string.planner_refreshed))
    }

    /** What the user scheduled and has gone by: never moved on its own (ADR 0046). */
    val toReschedule: StateFlow<List<ScheduledTask>> =
        combine(source.observeScheduled(), state.filterNotNull()) { tasks, current ->
            tasks.filter { it.needsRescheduling(current.now) }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    private val routineCommands = PlannerRoutineCommands(source, routines, state, queue, viewModelScope)
    private val writer = PlanWriter(events, zones, state, queue, viewModelScope)
    private val morning = MorningPlan(events, source, zones, state, writer, queue, viewModelScope)

    internal val schedule = PlannerSchedule(source, events, state, queue, viewModelScope, autoTrips)

    val waiting: StateFlow<List<WaitingTask>> =
        source.observeWaiting().stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    /** Saves the kept-free times; [names] defaults to the ones already given, for the ranges that are left. */
    fun saveBlockedHours(
        ranges: List<IntRange>,
        scope: BlockedScope,
        names: Map<IntRange, String> = state.value?.blockedNames.orEmpty(),
    ) {
        val current = day.value
        viewModelScope.launch {
            source.setBlockedHours(current, ranges, scope, names.filterKeys { it in ranges })
        }
    }

    /** What the user says about the day shown. */
    internal val settings = PlannerDaySettings(source, viewModelScope) { day.value }

    /** Whether to put today's proposal in front of the user (spec §7). */
    val shouldProposeMorningPlan: StateFlow<Boolean> = morning.shouldPropose

    /** Drag, keyboard or screen-reader move of a stored event or block (proposals are not stored yet). */
    fun moveItem(item: CalendarItem, days: Int, minutes: Int) = mover.move(item, days, minutes)

    fun resizeItem(item: CalendarItem, minutes: Int) = resizer.resize(item, minutes)

    fun shiftDay(days: Int) = showDay(day.value.plus(days, DateTimeUnit.DAY))

    fun goToday() = showDay(clock.today(zones.current()))

    fun showDay(shown: LocalDate) {
        day.value = shown
        excluded.value = emptySet()
        replanDismissed.value = false
    }

    /** Hides the replanning proposal until the day changes. */
    fun dismissReplanning() {
        replanDismissed.value = true
    }

    fun selectRoutineVariant(routineId: String, variant: RoutineVariant) =
        routineCommands.selectVariant(day.value, routineId, variant)

    fun startRoutine(routineId: String, variant: RoutineVariant, onStarted: (String) -> Unit) =
        routineCommands.start(routineId, variant, onStarted)

    /** Leaves a task out of today's plan, or brings it back. Only for this session. */
    fun toggleExcluded(taskId: String) {
        excluded.value = if (taskId in excluded.value) excluded.value - taskId else excluded.value + taskId
    }

    /** Writes the proposal to the calendar, replacing the Planner's earlier blocks from now on. */
    fun apply() = writer.write()

    fun applyMorningProposal() = morning.apply()

    fun dismissMorningProposal() = state.value?.today?.let(morning::dismiss) ?: Unit
}
