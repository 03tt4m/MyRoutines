package it.matteopinna.myroutines.feature.calendar.presentation.review

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.core.task.TaskCheck
import it.matteopinna.myroutines.core.time.ZoneProvider
import it.matteopinna.myroutines.core.time.today
import it.matteopinna.myroutines.designsystem.component.MessageQueue
import it.matteopinna.myroutines.designsystem.component.UserMessage
import it.matteopinna.myroutines.feature.calendar.domain.CalendarFeed
import it.matteopinna.myroutines.feature.calendar.domain.ItemType
import it.matteopinna.myroutines.feature.calendar.domain.ReviewRepository
import it.matteopinna.myroutines.feature.calendar.domain.review.DayReview
import it.matteopinna.myroutines.feature.calendar.domain.review.DaySummary
import it.matteopinna.myroutines.feature.calendar.domain.review.PlanReview
import it.matteopinna.myroutines.feature.calendar.domain.review.ReviewKind
import it.matteopinna.myroutines.feature.calendar.domain.review.ReviewState
import it.matteopinna.myroutines.feature.calendar.domain.review.ReviewTask
import it.matteopinna.myroutines.feature.calendar.resources.Res
import it.matteopinna.myroutines.feature.calendar.resources.review_moved
import it.matteopinna.myroutines.feature.calendar.resources.review_saved
import it.matteopinna.myroutines.feature.calendar.resources.review_skipped
import it.matteopinna.myroutines.feature.calendar.resources.review_task_done
import it.matteopinna.myroutines.feature.calendar.resources.review_task_skipped
import it.matteopinna.myroutines.feature.calendar.resources.review_unplanned
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.plus
import kotlin.time.Clock

private const val STOP_TIMEOUT_MS = 5_000L

data class DayReviewUiState(
    val day: LocalDate,
    val today: LocalDate,
    val summary: DaySummary,
    val saved: PlanReview?,
) {
    val tomorrow: LocalDate get() = day.plus(1, DateTimeUnit.DAY)
}

/** Daily review (spec §7): what was planned, done and missed, and the preparation of the next day. */
@OptIn(ExperimentalCoroutinesApi::class)
class DayReviewViewModel(
    private val reviews: ReviewRepository,
    private val check: TaskCheck,
    private val feed: CalendarFeed,
    private val clock: Clock,
    private val zones: ZoneProvider,
) : ViewModel() {
    private val queue = MessageQueue()
    val messages = queue.messages
    private val day = MutableStateFlow(clock.today(zones.current()))

    val state: StateFlow<DayReviewUiState?> =
        day
            .flatMapLatest { selected ->
                val zone = zones.current()
                val summary = summary(selected, zone)
                combine(summary, reviews.observe(ReviewKind.DAY, selected)) { data, saved ->
                    DayReviewUiState(selected, clock.today(zone), data, saved)
                }
            }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), null)

    private fun summary(day: LocalDate, zone: TimeZone): Flow<DaySummary> =
        combine(
            reviews.observeTasks(day, zone),
            reviews.observeActivity(day, zone),
            reviews.observePlannedMinutes(day),
            feed.observe(day, day, zone),
        ) { tasks, activity, plannedMinutes, items ->
            val routines = items.filter { it.type == ItemType.ROUTINE && it.touches(day) }
            DayReview.summarize(day, tasks, activity, plannedMinutes, routines.count { it.done }, routines.size)
        }

    fun shiftDay(days: Int) {
        val next = day.value.plus(days, DateTimeUnit.DAY)
        if (next <= clock.today(zones.current())) day.value = next
    }

    fun goToday() {
        day.value = clock.today(zones.current())
    }

    fun close(rating: Int?, note: String) = save(ReviewState.DONE, rating, note)

    fun skip() = save(ReviewState.SKIPPED, null, "")

    private fun save(state: ReviewState, rating: Int?, note: String) {
        val current = day.value
        viewModelScope.launch {
            val outcome = reviews.save(PlanReview(ReviewKind.DAY, current, state, rating, note))
            if (outcome is Outcome.Success) {
                queue.send(
                    UserMessage(
                        if (state ==
                            ReviewState.DONE
                        ) {
                            Res.string.review_saved
                        } else {
                            Res.string.review_skipped
                        },
                    ),
                )
            } else {
                queue.reportFailure(outcome)
            }
        }
    }

    /** Moves open tasks to the next day; the message offers to put them back. */
    fun moveToTomorrow(tasks: List<ReviewTask>) = replan(tasks, day.value.plus(1, DateTimeUnit.DAY))

    /** Takes the planned day away: the task goes back among those to plan. */
    fun unplan(task: ReviewTask) = replan(listOf(task), null)

    /** "Fatta": ticks the task off from the review; a task that needs its own page's questions opens it instead. */
    fun complete(task: ReviewTask, onNeedsPage: (String) -> Unit) {
        viewModelScope.launch {
            when (val outcome = check.complete(task.id)) {
                is Outcome.Failure -> {
                    queue.reportFailure(outcome)
                }

                is Outcome.Success -> {
                    if (outcome.value) {
                        val undo: () -> Unit = { viewModelScope.launch { queue.reportFailure(check.reopen(task.id)) } }
                        queue.send(UserMessage(Res.string.review_task_done, undo = undo))
                    } else {
                        onNeedsPage(task.id)
                    }
                }
            }
        }
    }

    /** "Salta": closes the task as skipped, so no later plan offers it again. */
    fun skipTask(task: ReviewTask) {
        viewModelScope.launch {
            when (val outcome = reviews.skipTasks(listOf(task.id))) {
                is Outcome.Failure -> {
                    queue.reportFailure(outcome)
                }

                is Outcome.Success -> {
                    val undo: () -> Unit = { viewModelScope.launch { reviews.restoreStates(outcome.value) } }
                    queue.send(UserMessage(Res.string.review_task_skipped, undo = undo))
                }
            }
        }
    }

    private fun replan(tasks: List<ReviewTask>, to: LocalDate?) {
        if (tasks.isEmpty()) return
        val before = tasks.associate { it.id to it.plannedDate }
        viewModelScope.launch {
            val outcome = reviews.setPlannedDates(tasks.associate { it.id to to })
            if (outcome is Outcome.Success) {
                val text = if (to == null) Res.string.review_unplanned else Res.string.review_moved
                queue.send(UserMessage(text, undo = { viewModelScope.launch { reviews.setPlannedDates(before) } }))
            } else {
                queue.reportFailure(outcome)
            }
        }
    }
}
