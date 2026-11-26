package it.matteopinna.myroutines.feature.calendar.presentation.planner

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.core.time.today
import it.matteopinna.myroutines.designsystem.component.MessageQueue
import it.matteopinna.myroutines.designsystem.component.UserMessage
import it.matteopinna.myroutines.feature.calendar.domain.CalendarEvent
import it.matteopinna.myroutines.feature.calendar.domain.CalendarFeed
import it.matteopinna.myroutines.feature.calendar.domain.CalendarItem
import it.matteopinna.myroutines.feature.calendar.domain.EventKind
import it.matteopinna.myroutines.feature.calendar.domain.EventOrigin
import it.matteopinna.myroutines.feature.calendar.domain.EventRepository
import it.matteopinna.myroutines.feature.calendar.domain.ItemRef
import it.matteopinna.myroutines.feature.calendar.domain.ItemType
import it.matteopinna.myroutines.feature.calendar.domain.PLAN_BUSY_TYPES
import it.matteopinna.myroutines.feature.calendar.domain.PlannerSource
import it.matteopinna.myroutines.feature.calendar.domain.planner.Availability
import it.matteopinna.myroutines.feature.calendar.domain.planner.Candidate
import it.matteopinna.myroutines.feature.calendar.domain.planner.DayPlan
import it.matteopinna.myroutines.feature.calendar.domain.planner.DayPlanner
import it.matteopinna.myroutines.feature.calendar.domain.planner.DayProfile
import it.matteopinna.myroutines.feature.calendar.domain.planner.PlannerScoring
import it.matteopinna.myroutines.feature.calendar.domain.planner.ProposedBlock
import it.matteopinna.myroutines.feature.calendar.domain.planner.Scored
import it.matteopinna.myroutines.feature.calendar.domain.planner.minuteOfDay
import it.matteopinna.myroutines.feature.calendar.domain.planner.toTime
import it.matteopinna.myroutines.feature.calendar.domain.toItems
import it.matteopinna.myroutines.feature.calendar.presentation.EventMover
import it.matteopinna.myroutines.feature.calendar.resources.Res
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
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock

private const val STOP_TIMEOUT_MS = 5_000L
private const val TICK_MS = 30_000L
private const val MINUTES_PER_DAY = 24 * 60
private const val ROUND_MINUTES = 5

data class PlannerUiState(
    val day: LocalDate,
    val today: LocalDate,
    val now: LocalDateTime,
    val profile: DayProfile,
    val availability: Availability,
    val plan: DayPlan,
    /** Every candidate with its score, best first, and where the plan puts it. */
    val ranked: List<Pair<Scored, ProposedBlock?>>,
    val excluded: List<Candidate>,
    val timeline: List<CalendarItem>,
    /** The proposal is already in the calendar. */
    val saved: Boolean,
) {
    val canPlan: Boolean get() = day >= today
}

private data class DayData(
    val events: List<CalendarEvent>,
    val others: List<CalendarItem>,
    val profile: DayProfile,
    val availability: Availability,
)

/**
 * Daily Planner (spec §7): proposes a realistic plan from tasks, commitments and availability, explains
 * every choice and writes it to the calendar only when the user applies it.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class PlannerViewModel(
    private val events: EventRepository,
    feed: CalendarFeed,
    private val source: PlannerSource,
    private val clock: Clock,
) : ViewModel() {
    private val queue = MessageQueue()
    val messages = queue.messages
    private val mover = EventMover(events, queue, viewModelScope)
    private val day = MutableStateFlow(clock.today())
    private val excluded = MutableStateFlow<Set<String>>(emptySet())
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
            combine(
                events.observeBetween(selected, selected),
                feed.observe(selected, selected, zone),
                profileAndAvailability,
            ) { list, others, (profile, availability) ->
                DayData(list, others, profile, availability)
            }
        }

    val state: StateFlow<PlannerUiState?> =
        combine(day, dayData, source.observeCandidates(), excluded, now) { selected, data, candidates, off, time ->
            build(selected, data, candidates, off, time)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), null)

    private fun build(
        day: LocalDate,
        data: DayData,
        candidates: List<Candidate>,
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
                .filter {
                    it.kind == EventKind.BLOCK && it.taskId != null
                }.mapNotNullTo(mutableSetOf()) { it.taskId }
        val busy =
            (eventItems + data.others)
                .filter { !it.allDay && it.type in PLAN_BUSY_TYPES && it.touches(day) }
                .map { it.minutesOn(day) }
        val scored =
            candidates
                .filter { it.id !in scheduledTasks && it.id !in excludedIds }
                .map { PlannerScoring.score(it, day) }
        val plan = DayPlanner.plan(data.availability, fromMinute, busy, scored)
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
            plan = plan,
            ranked = scored.sortedByDescending { it.score }.map { it to byTask[it.candidate.id] },
            excluded = candidates.filter { it.id in excludedIds },
            timeline = (eventItems + data.others + proposal).sortedWith(compareBy({ !it.allDay }, { it.start })),
            saved = stored == proposed,
        )
    }

    /** Today the plan starts from now, rounded up; a past day has nothing left to plan. */
    private fun startMinute(day: LocalDate, now: LocalDateTime): Int =
        when {
            day < now.date -> MINUTES_PER_DAY
            day > now.date -> 0
            else -> (now.hour * 60 + now.minute + ROUND_MINUTES - 1) / ROUND_MINUTES * ROUND_MINUTES
        }

    private fun CalendarEvent.blockKey(): Triple<String, Int, Int>? {
        val task = taskId ?: return null
        val start = startTime ?: return null
        val end = endTime ?: return null
        return Triple(task, start.minuteOfDay(), end.minuteOfDay())
    }

    private fun ProposedBlock.toItem(day: LocalDate) =
        CalendarItem(
            key = "proposal-${scored.candidate.id}",
            ref = ItemRef.Task(scored.candidate.id),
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
    }

    fun goToday() {
        day.value = clock.today()
        excluded.value = emptySet()
    }

    fun setProfile(profile: DayProfile) {
        val current = day.value
        viewModelScope.launch { source.setProfile(current, profile) }
    }

    fun saveAvailability(profile: DayProfile, availability: Availability) {
        if (!availability.isValid()) return
        viewModelScope.launch { source.setAvailability(profile, availability) }
    }

    /** Leaves a task out of today's plan, or brings it back. Only for this session. */
    fun toggleExcluded(taskId: String) {
        excluded.value = if (taskId in excluded.value) excluded.value - taskId else excluded.value + taskId
    }

    /** Writes the proposal to the calendar, replacing the Planner's earlier blocks from now on. */
    fun apply() {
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
                    taskId = it.scored.candidate.id,
                    origin = EventOrigin.PLANNER,
                )
            }
        viewModelScope.launch {
            val outcome = events.replacePlannerBlocks(current.day, startMinute(current.day, current.now), blocks)
            if (outcome is Outcome.Success) {
                queue.send(
                    UserMessage(Res.string.planner_saved),
                )
            } else {
                queue.reportFailure(outcome)
            }
        }
    }
}
