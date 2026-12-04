package it.matteopinna.myroutines.feature.calendar.presentation.review

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.core.time.ZoneProvider
import it.matteopinna.myroutines.core.time.today
import it.matteopinna.myroutines.designsystem.component.MessageQueue
import it.matteopinna.myroutines.designsystem.component.UserMessage
import it.matteopinna.myroutines.feature.calendar.domain.CalendarEvent
import it.matteopinna.myroutines.feature.calendar.domain.CalendarFeed
import it.matteopinna.myroutines.feature.calendar.domain.CalendarItem
import it.matteopinna.myroutines.feature.calendar.domain.EventOrigin
import it.matteopinna.myroutines.feature.calendar.domain.EventRepository
import it.matteopinna.myroutines.feature.calendar.domain.PLAN_BUSY_TYPES
import it.matteopinna.myroutines.feature.calendar.domain.PlannerSource
import it.matteopinna.myroutines.feature.calendar.domain.ReviewRepository
import it.matteopinna.myroutines.feature.calendar.domain.planner.Availability
import it.matteopinna.myroutines.feature.calendar.domain.planner.Candidate
import it.matteopinna.myroutines.feature.calendar.domain.planner.DayPlanner
import it.matteopinna.myroutines.feature.calendar.domain.planner.DayProfile
import it.matteopinna.myroutines.feature.calendar.domain.planner.PlannerScoring
import it.matteopinna.myroutines.feature.calendar.domain.planner.ScoreWeights
import it.matteopinna.myroutines.feature.calendar.domain.planner.Scored
import it.matteopinna.myroutines.feature.calendar.domain.review.DayLoad
import it.matteopinna.myroutines.feature.calendar.domain.review.PlanReview
import it.matteopinna.myroutines.feature.calendar.domain.review.ReviewKind
import it.matteopinna.myroutines.feature.calendar.domain.review.ReviewState
import it.matteopinna.myroutines.feature.calendar.domain.review.WeekPlanner
import it.matteopinna.myroutines.feature.calendar.domain.review.weekStart
import it.matteopinna.myroutines.feature.calendar.domain.toItems
import it.matteopinna.myroutines.feature.calendar.resources.Res
import it.matteopinna.myroutines.feature.calendar.resources.week_applied
import it.matteopinna.myroutines.feature.calendar.resources.week_saved
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock

private const val STOP_TIMEOUT_MS = 5_000L
private const val DAYS_IN_WEEK = 7
private const val ROUND_MINUTES = 5

/** One day of the week being planned. [tasks] are the open tasks planned on it, proposal included. */
data class WeekDay(
    val load: DayLoad,
    val profile: DayProfile,
    val commitmentMinutes: Int,
    val tasks: List<WeekTask>,
) {
    val day: LocalDate get() = load.day
}

data class WeekTask(
    val scored: Scored,
    val minutes: Int,
    /** Only in the proposal, not saved yet. */
    val proposed: Boolean,
)

data class WeekPlanUiState(
    val weekStart: LocalDate,
    val today: LocalDate,
    val days: List<WeekDay>,
    /** Open tasks with no day this week (or a day already gone), best first, proposal excluded. */
    val unplanned: List<Scored>,
    /** Tasks the proposal could not fit. */
    val left: List<Scored>,
    val hasProposal: Boolean,
    val saved: PlanReview?,
    val byId: Map<String, Scored>,
    val defaultMinutes: Int,
) {
    val weekEnd: LocalDate get() = weekStart.plus(DAYS_IN_WEEK - 1, DateTimeUnit.DAY)
    val canPlan: Boolean get() = weekEnd >= today
}

private data class WeekData(
    val start: LocalDate,
    val saved: PlanReview?,
    val events: List<CalendarEvent>,
    val items: List<CalendarItem>,
    val profiles: List<DayProfile>,
    val availability: Map<DayProfile, Availability>,
)

/**
 * Weekly planning (spec §7): the load of each day against its free time, a balanced proposal for the
 * tasks without a day, and the profile of each day. Nothing is written until the user applies it.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class WeekPlanViewModel(
    private val events: EventRepository,
    private val feed: CalendarFeed,
    private val source: PlannerSource,
    private val reviews: ReviewRepository,
    private val clock: Clock,
    private val zones: ZoneProvider,
) : ViewModel() {
    private val queue = MessageQueue()
    val messages = queue.messages
    private val week = MutableStateFlow(clock.today(zones.current()).weekStart())
    private val proposal = MutableStateFlow<Map<String, LocalDate>>(emptyMap())
    private val zone: TimeZone get() = zones.current()

    private val weekData: Flow<WeekData> =
        week.flatMapLatest { start ->
            val end = start.plus(DAYS_IN_WEEK - 1, DateTimeUnit.DAY)
            val days = (0 until DAYS_IN_WEEK).map { start.plus(it, DateTimeUnit.DAY) }
            val profiles = combine(days.map { source.observeProfile(it) }) { it.toList() }
            val availability =
                profiles.flatMapLatest { list ->
                    combine(
                        list.distinct().map { profile ->
                            source.observeAvailability(profile).map { profile to it }
                        },
                    ) {
                        it.toMap()
                    }
                }
            combine(
                events.observeBetween(start, end),
                feed.observe(start, end, zone),
                profiles,
                availability,
                reviews.observe(ReviewKind.WEEK, start),
            ) { list, items, p, a, saved ->
                WeekData(start, saved, list, items, p, a)
            }
        }

    private val weights: Flow<ScoreWeights> = source.observeWeights()

    val state: StateFlow<WeekPlanUiState?> =
        combine(weekData, source.observeCandidates(), weights, proposal) { data, candidates, weights, proposed ->
            build(data, candidates, weights, proposed)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), null)

    private fun build(
        data: WeekData,
        candidates: List<Candidate>,
        weights: ScoreWeights,
        proposed: Map<String, LocalDate>,
    ): WeekPlanUiState {
        val zone = zone
        val start = data.start
        val now = clock.now().toLocalDateTime(zone)
        val today = now.date
        val end = start.plus(DAYS_IN_WEEK - 1, DateTimeUnit.DAY)
        val scoreDay = maxOf(today, start)
        // The Planner's blocks are the tasks themselves: counting them as commitments would count them twice.
        val commitments =
            data.events.filter { it.origin != EventOrigin.PLANNER }.flatMap { it.toItems(start, end, zone) } +
                data.items
        val scored = candidates.associate { it.id to PlannerScoring.score(it, scoreDay, weights = weights) }
        val days =
            (0 until DAYS_IN_WEEK).map { offset ->
                val day = start.plus(offset, DateTimeUnit.DAY)
                val profile = data.profiles.getOrElse(offset) { DayProfile.NORMAL }
                val availability = data.availability[profile] ?: profile.defaults
                val busy =
                    commitments
                        .filter { !it.allDay && it.type in PLAN_BUSY_TYPES && it.touches(day) }
                        .map { it.minutesOn(day) }
                val fromMinute =
                    when {
                        day < today -> MINUTES_PER_DAY
                        day > today -> 0
                        else -> (now.hour * 60 + now.minute + ROUND_MINUTES - 1) / ROUND_MINUTES * ROUND_MINUTES
                    }
                val capacity = DayPlanner.plan(availability, fromMinute, busy, emptyList()).capacityMinutes
                val tasks =
                    candidates
                        .filter { (proposed[it.id] ?: it.plannedDate) == day }
                        .map {
                            WeekTask(
                                scored.getValue(it.id),
                                it.plannedLength ?: availability.defaultTaskMinutes,
                                it.id in proposed,
                            )
                        }.sortedByDescending { it.scored.score }
                WeekDay(
                    load = DayLoad(day, capacity, tasks.sumOf { it.minutes }),
                    profile = profile,
                    commitmentMinutes = busy.sumOf { it.last - it.first },
                    tasks = tasks,
                )
            }
        val unplanned =
            candidates
                .filter {
                    it.id !in proposed &&
                        // A task that starts after this week has nowhere to go in it.
                        it.hasStartedBy(end) &&
                        it.plannedDate.let { planned ->
                            planned == null || planned < scoreDay
                        }
                }.map { scored.getValue(it.id) }
                .sortedByDescending { it.score }
        val firstOpen = days.firstOrNull { it.day >= today } ?: days.first()
        return WeekPlanUiState(
            weekStart = start,
            today = today,
            days = days,
            byId = scored,
            defaultMinutes = (data.availability[firstOpen.profile] ?: firstOpen.profile.defaults).defaultTaskMinutes,
            unplanned = unplanned,
            left = if (proposed.isEmpty()) emptyList() else unplanned,
            hasProposal = proposed.isNotEmpty(),
            saved = data.saved,
        )
    }

    fun shiftWeek(weeks: Int) {
        week.value = week.value.plus(weeks * DAYS_IN_WEEK, DateTimeUnit.DAY)
        proposal.value = emptyMap()
    }

    fun goThisWeek() {
        week.value = clock.today(zones.current()).weekStart()
        proposal.value = emptyMap()
    }

    fun setProfile(day: LocalDate, profile: DayProfile) {
        viewModelScope.launch { source.setProfile(day, profile) }
    }

    /** Spreads the tasks without a day over the days left, as a proposal to review. */
    fun propose() {
        val current = state.value ?: return
        if (!current.canPlan) return
        val from = maxOf(current.today, current.weekStart)
        val result =
            WeekPlanner.distribute(
                loads = current.days.map { it.load },
                tasks = current.unplanned,
                from = from,
                defaultMinutes = current.defaultMinutes,
            )
        proposal.value = result.assignments
    }

    fun discardProposal() {
        proposal.value = emptyMap()
    }

    /** Writes the proposal as planned days. The message can put the old days back. */
    fun applyProposal() {
        val changes = proposal.value
        if (changes.isEmpty()) return
        val known = state.value?.byId.orEmpty()
        setDays(changes, changes.keys.associateWith { known[it]?.candidate?.plannedDate })
        proposal.value = emptyMap()
    }

    /** Moves one task to [day], or out of the week with null. */
    fun moveTask(task: Scored, day: LocalDate?) {
        if (task.candidate.id in proposal.value) {
            proposal.value =
                if (day == null) proposal.value - task.candidate.id else proposal.value + (task.candidate.id to day)
            return
        }
        setDays(mapOf(task.candidate.id to day), mapOf(task.candidate.id to task.candidate.plannedDate))
    }

    private fun setDays(changes: Map<String, LocalDate?>, before: Map<String, LocalDate?>) {
        viewModelScope.launch {
            val outcome = reviews.setPlannedDates(changes)
            if (outcome is Outcome.Success) {
                queue.send(
                    UserMessage(
                        Res.string.week_applied,
                        undo = { viewModelScope.launch { reviews.setPlannedDates(before) } },
                    ),
                )
            } else {
                queue.reportFailure(outcome)
            }
        }
    }

    fun close(note: String) {
        val start = week.value
        viewModelScope.launch {
            val outcome = reviews.save(PlanReview(ReviewKind.WEEK, start, ReviewState.DONE, note = note))
            if (outcome is Outcome.Success) {
                queue.send(
                    UserMessage(Res.string.week_saved),
                )
            } else {
                queue.reportFailure(outcome)
            }
        }
    }

    private companion object {
        const val MINUTES_PER_DAY = 24 * 60
    }
}
