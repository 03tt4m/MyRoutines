package it.matteopinna.myroutines.feature.tasks.presentation.today

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.core.time.ZoneProvider
import it.matteopinna.myroutines.core.time.localDate
import it.matteopinna.myroutines.core.time.today
import it.matteopinna.myroutines.designsystem.component.MessageQueue
import it.matteopinna.myroutines.designsystem.component.UserMessage
import it.matteopinna.myroutines.feature.tasks.data.OverdueSettings
import it.matteopinna.myroutines.feature.tasks.data.ParentCompletionSettings
import it.matteopinna.myroutines.feature.tasks.domain.DependencyRepository
import it.matteopinna.myroutines.feature.tasks.domain.InboxRepository
import it.matteopinna.myroutines.feature.tasks.domain.OverduePolicy
import it.matteopinna.myroutines.feature.tasks.domain.OverdueRepository
import it.matteopinna.myroutines.feature.tasks.domain.Task
import it.matteopinna.myroutines.feature.tasks.domain.TaskRepository
import it.matteopinna.myroutines.feature.tasks.domain.needsRescheduling
import it.matteopinna.myroutines.feature.tasks.domain.todayAgenda
import it.matteopinna.myroutines.feature.tasks.presentation.inbox.STOP_TIMEOUT_MS
import it.matteopinna.myroutines.feature.tasks.presentation.tasks.TaskActions
import it.matteopinna.myroutines.feature.tasks.resources.Res
import it.matteopinna.myroutines.feature.tasks.resources.overdue_moved
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock

private const val MINUTE_MS = 60_000L
private const val MINUTES_PER_HOUR = 60

data class TodayUiState(
    val today: LocalDate,
    val agenda: List<Task>,
    val completedToday: Int,
    val inboxCount: Int,
    /** Late tasks Today offers to move, empty when the policy only marks them or the user said "Non ora". */
    val overdueProposal: List<Task> = emptyList(),
    /** Scheduled by the user, gone by and still open; not repeated in [agenda]. */
    val toReschedule: List<Task> = emptyList(),
    /** Finished today, the latest first. */
    val completed: List<Task> = emptyList(),
    val nowMinute: Int = 0,
)

class TodayViewModel(
    repository: TaskRepository,
    inbox: InboxRepository,
    private val clock: Clock,
    private val zones: ZoneProvider,
    dependencies: DependencyRepository,
    private val overdue: OverdueRepository,
    overdueSettings: OverdueSettings,
    parentCompletion: ParentCompletionSettings,
) : ViewModel() {
    private val proposalDismissed = MutableStateFlow(false)

    private val queue = MessageQueue()
    val messages = queue.messages
    internal val actions =
        TaskActions(repository, dependencies, parentCompletion, queue, viewModelScope) {
            clock.now().toLocalDateTime(zones.current())
        }

    val state: StateFlow<TodayUiState?> =
        combine(
            combine(repository.observeTopLevel(), everyMinute()) { tasks, _ -> tasks },
            inbox.observeOpen(),
            overdueSettings.observe(),
            proposalDismissed,
        ) { tasks, captures, policy, dismissed ->
            val today = clock.today(zones.current())
            val late = tasks.filter { it.state.isOpen && it.dueDate != null && it.dueDate < today }
            val now = clock.now().toLocalDateTime(zones.current())
            val gone = tasks.filter { it.needsRescheduling(now) }
            val goneIds = gone.mapTo(mutableSetOf()) { it.id }
            val completed = tasks.filter { it.isCompleted && it.completedAt?.localDate(zones.current()) == today }
            TodayUiState(
                toReschedule = gone,
                today = today,
                agenda = todayAgenda(tasks, today).filterNot { it.id in goneIds },
                completedToday = completed.size,
                completed = completed.sortedByDescending { it.completedAt },
                nowMinute = now.hour * MINUTES_PER_HOUR + now.minute,
                inboxCount = captures.size,
                overdueProposal = if (policy == OverduePolicy.MARK || dismissed) emptyList() else late,
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), null)

    /** A fixed time goes by without any change in the data. */
    private fun everyMinute() =
        flow {
            while (true) {
                emit(Unit)
                delay(MINUTE_MS)
            }
        }

    fun toggleCompleted(task: Task) = actions.toggleCompleted(task)

    /** Moves every late deadline to today or tomorrow; the first deadlines stay in the history. */
    fun moveOverdue(daysFromToday: Int) {
        val ids =
            state.value
                ?.overdueProposal
                ?.map { it.id }
                .orEmpty()
        if (ids.isEmpty()) return
        viewModelScope.launch {
            val outcome = overdue.reschedule(ids, clock.today(zones.current()).plus(daysFromToday, DateTimeUnit.DAY))
            if (outcome is Outcome.Success) {
                queue.send(
                    UserMessage(Res.string.overdue_moved),
                )
            } else {
                queue.reportFailure(outcome)
            }
        }
    }

    fun dismissOverdue() {
        proposalDismissed.value = true
    }
}
