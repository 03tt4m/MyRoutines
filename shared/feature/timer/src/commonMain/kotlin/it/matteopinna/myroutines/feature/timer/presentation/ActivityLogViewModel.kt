package it.matteopinna.myroutines.feature.timer.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.core.time.ZoneProvider
import it.matteopinna.myroutines.core.time.today
import it.matteopinna.myroutines.designsystem.component.MessageQueue
import it.matteopinna.myroutines.designsystem.component.UserMessage
import it.matteopinna.myroutines.feature.timer.domain.Activity
import it.matteopinna.myroutines.feature.timer.domain.ActivityDraft
import it.matteopinna.myroutines.feature.timer.domain.ActivityRepository
import it.matteopinna.myroutines.feature.timer.domain.AttributionOption
import it.matteopinna.myroutines.feature.timer.domain.AttributionOptions
import it.matteopinna.myroutines.feature.timer.domain.TaskOption
import it.matteopinna.myroutines.feature.timer.domain.TaskOptions
import it.matteopinna.myroutines.feature.timer.resources.Res
import it.matteopinna.myroutines.feature.timer.resources.activity_deleted
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import kotlin.time.Clock
import kotlin.time.Duration

private const val STOP_TIMEOUT_MS = 5_000L

data class ActivityLogUiState(
    val day: LocalDate,
    val today: LocalDate,
    val entries: List<Activity>,
    val total: Duration,
    val tasks: List<TaskOption>,
    val attributionOptions: List<AttributionOption> = emptyList(),
)

/** The Activity Ledger of one day, with manual entries and corrections. */
class ActivityLogViewModel(
    private val activities: ActivityRepository,
    taskOptions: TaskOptions,
    attributionOptions: AttributionOptions,
    private val clock: Clock,
    private val zones: ZoneProvider,
) : ViewModel() {
    private val timeZone = zones.current()
    private val queue = MessageQueue()
    val messages = queue.messages
    private val day = MutableStateFlow(clock.today(timeZone))

    @OptIn(ExperimentalCoroutinesApi::class)
    private val entries =
        day.flatMapLatest { date ->
            activities
                .observeBetween(date.atStartOfDayIn(timeZone), date.plus(DatePeriod(days = 1)).atStartOfDayIn(timeZone))
                .map { date to it }
        }

    val state: StateFlow<ActivityLogUiState?> =
        combine(entries, taskOptions.observeOpen(), attributionOptions.observe()) { (date, list), tasks, options ->
            ActivityLogUiState(
                day = date,
                today = clock.today(timeZone),
                entries = list,
                total = list.fold(Duration.ZERO) { sum, entry -> sum + entry.duration },
                tasks = tasks,
                attributionOptions = options,
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), null)

    fun previousDay() = day.update { it.minus(DatePeriod(days = 1)) }

    fun nextDay() = day.update { it.plus(DatePeriod(days = 1)) }

    fun goToToday() {
        day.value = clock.today(timeZone)
    }

    fun add(draft: ActivityDraft, onSaved: () -> Unit) =
        viewModelScope.launch {
            val outcome = activities.add(draft)
            if (outcome is Outcome.Success) onSaved() else queue.reportFailure(outcome)
        }

    fun correct(id: String, draft: ActivityDraft, reason: String?, onSaved: () -> Unit) =
        viewModelScope.launch {
            val outcome = activities.correct(id, draft, reason)
            if (outcome is Outcome.Success) onSaved() else queue.reportFailure(outcome)
        }

    fun delete(id: String) =
        viewModelScope.launch {
            val outcome = activities.delete(id)
            if (outcome is Outcome.Success) {
                queue.send(UserMessage(Res.string.activity_deleted, undo = { restore(id) }))
            } else {
                queue.reportFailure(outcome)
            }
        }

    private fun restore(id: String) = viewModelScope.launch { queue.reportFailure(activities.restore(id)) }
}
