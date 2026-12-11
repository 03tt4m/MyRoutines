package it.matteopinna.myroutines.feature.calendar.presentation.review

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.core.time.ZoneProvider
import it.matteopinna.myroutines.core.time.today
import it.matteopinna.myroutines.database.PlaceRepository
import it.matteopinna.myroutines.designsystem.component.MessageQueue
import it.matteopinna.myroutines.designsystem.component.UserMessage
import it.matteopinna.myroutines.feature.calendar.domain.CalendarFeed
import it.matteopinna.myroutines.feature.calendar.domain.EventRepository
import it.matteopinna.myroutines.feature.calendar.domain.PlannerSource
import it.matteopinna.myroutines.feature.calendar.domain.ReviewRepository
import it.matteopinna.myroutines.feature.calendar.domain.planner.BlockedScope
import it.matteopinna.myroutines.feature.calendar.domain.planner.Rest
import it.matteopinna.myroutines.feature.calendar.domain.planner.ScoreWeights
import it.matteopinna.myroutines.feature.calendar.domain.planner.Scored
import it.matteopinna.myroutines.feature.calendar.domain.review.PlanReview
import it.matteopinna.myroutines.feature.calendar.domain.review.ReviewKind
import it.matteopinna.myroutines.feature.calendar.domain.review.ReviewState
import it.matteopinna.myroutines.feature.calendar.domain.review.WeekPlanner
import it.matteopinna.myroutines.feature.calendar.domain.review.weekStart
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
import kotlinx.datetime.plus
import kotlin.time.Clock

private const val STOP_TIMEOUT_MS = 5_000L

internal const val DAYS_IN_WEEK = 7

/**
 * Weekly planning (spec §7): the load of each day against its free time, a balanced proposal for the
 * tasks without a day. Nothing is written until the user applies it.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class WeekPlanViewModel(
    events: EventRepository,
    feed: CalendarFeed,
    private val source: PlannerSource,
    private val reviews: ReviewRepository,
    private val clock: Clock,
    private val zones: ZoneProvider,
    places: PlaceRepository? = null,
) : ViewModel() {
    private val queue = MessageQueue()
    val messages = queue.messages
    private val week = MutableStateFlow(clock.today(zones.current()).weekStart())
    private val proposal = MutableStateFlow<Map<String, LocalDate>>(emptyMap())

    private val builder = WeekPlanBuilder(clock, zones)
    private val weekSource = WeekDataSource(events, feed, source, reviews, zones, places)
    private val weekData: Flow<WeekData> = week.flatMapLatest(weekSource::observe)

    private val weights: Flow<ScoreWeights> = source.observeWeights()

    val state: StateFlow<WeekPlanUiState?> =
        combine(weekData, source.observeCandidates(), weights, proposal) { data, candidates, weights, proposed ->
            builder.build(data, candidates, weights, proposed)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), null)

    /** The rest and the kept-free times of [day], to change them from the week. */
    internal fun observeDayKept(day: LocalDate): Flow<DayKept> =
        combine(
            source.observeRest(day),
            source.observeBlockedHours(day),
            source.observeBlockedNames(day),
            ::DayKept,
        )

    fun setRest(day: LocalDate, rest: Rest, days: BlockedScope) {
        viewModelScope.launch { source.setRest(day, rest, days) }
    }

    internal fun setBlocked(day: LocalDate, ranges: List<IntRange>, days: BlockedScope, kept: DayKept) {
        viewModelScope.launch {
            source.setBlockedHours(day, ranges, days, kept.names.filterKeys { it in ranges })
        }
    }

    fun shiftWeek(weeks: Int) {
        week.value = week.value.plus(weeks * DAYS_IN_WEEK, DateTimeUnit.DAY)
        proposal.value = emptyMap()
    }

    fun goThisWeek() {
        week.value = clock.today(zones.current()).weekStart()
        proposal.value = emptyMap()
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
}
