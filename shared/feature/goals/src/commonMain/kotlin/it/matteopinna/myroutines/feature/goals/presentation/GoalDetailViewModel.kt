package it.matteopinna.myroutines.feature.goals.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.core.time.ZoneProvider
import it.matteopinna.myroutines.core.time.today
import it.matteopinna.myroutines.designsystem.component.MessageQueue
import it.matteopinna.myroutines.designsystem.component.UserMessage
import it.matteopinna.myroutines.feature.goals.domain.GoalDashboard
import it.matteopinna.myroutines.feature.goals.domain.GoalDashboardStore
import it.matteopinna.myroutines.feature.goals.domain.GoalEvaluator
import it.matteopinna.myroutines.feature.goals.domain.GoalEvent
import it.matteopinna.myroutines.feature.goals.domain.GoalHost
import it.matteopinna.myroutines.feature.goals.domain.GoalLink
import it.matteopinna.myroutines.feature.goals.domain.GoalRepository
import it.matteopinna.myroutines.feature.goals.domain.GoalState
import it.matteopinna.myroutines.feature.goals.domain.GoalStatus
import it.matteopinna.myroutines.feature.goals.domain.LinkOption
import it.matteopinna.myroutines.feature.goals.domain.LinkType
import it.matteopinna.myroutines.feature.goals.domain.ManualEntry
import it.matteopinna.myroutines.feature.goals.domain.Milestone
import it.matteopinna.myroutines.feature.goals.resources.Res
import it.matteopinna.myroutines.feature.goals.resources.entry_deleted
import it.matteopinna.myroutines.feature.goals.resources.entry_error
import it.matteopinna.myroutines.feature.goals.resources.goal_deleted
import it.matteopinna.myroutines.feature.goals.resources.link_removed
import it.matteopinna.myroutines.feature.goals.resources.milestone_deleted
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import kotlin.time.Clock

/** One goal: its evaluation, links, milestones, manual progress and history. Every change is saved at once. */
class GoalDetailViewModel(
    internal val goalId: String,
    internal val repository: GoalRepository,
    private val clock: Clock,
    private val zones: ZoneProvider,
    private val dashboardStore: GoalDashboardStore,
    internal val host: GoalHost? = null,
) : ViewModel() {
    internal val queue = MessageQueue()
    val messages = queue.messages
    val today: LocalDate get() = clock.today(zones.current())

    val status: StateFlow<GoalStatus?> =
        repository
            .observeAll(zones.current())
            .map { all ->
                all.firstOrNull { it.goal.id == goalId }?.let {
                    GoalEvaluator.evaluate(
                        it,
                        clock.today(zones.current()),
                    )
                }
            }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), null)

    val links: StateFlow<List<GoalLink>> = repository.observeLinks(goalId).stateIn(emptyList())

    val history: StateFlow<List<GoalEvent>> = repository.observeHistory(goalId).stateIn(emptyList())

    val linkOptions: StateFlow<List<LinkOption>> = repository.observeLinkOptions().stateIn(emptyList())

    /** Which blocks the page shows and in what order: this goal's own layout, or the shared one. */
    val dashboard: StateFlow<GoalDashboard> = dashboardStore.observeFor(goalId).stateIn(GoalDashboard())

    /** Whether this goal has its own layout, different from the shared default. */
    val isOverride: StateFlow<Boolean> =
        dashboardStore.observeOverride(goalId).map { it != null }.stateIn(false)

    fun setDashboard(layout: GoalDashboard) {
        viewModelScope.launch { dashboardStore.saveFor(goalId, layout) }
    }

    /** Saves [layout] as the default for every goal and drops this goal's override. */
    fun applyDashboardToAll(layout: GoalDashboard) {
        viewModelScope.launch {
            dashboardStore.save(layout)
            dashboardStore.clearOverride(goalId)
        }
    }

    /** Drops this goal's override so it follows the shared layout again. */
    fun resetDashboard() {
        viewModelScope.launch { dashboardStore.clearOverride(goalId) }
    }

    fun setState(state: GoalState, reason: String = "") = save { repository.setState(goalId, state, reason) }

    fun lowerTarget(to: Double, reason: String) {
        val levels = status.value?.goal?.levels ?: return
        val minimum = levels.minimum?.takeIf { it <= to }
        save { repository.resize(goalId, levels.copy(minimum = minimum, target = to), reason) }
    }

    fun moveDeadline(to: LocalDate, reason: String) {
        val goal = status.value?.goal ?: return
        save { repository.updateDetails(goal.copy(dueDate = to), reason) }
    }

    fun delete(onDeleted: () -> Unit) {
        viewModelScope.launch {
            val outcome = repository.delete(goalId)
            if (outcome is Outcome.Success) {
                onDeleted()
                queue.send(UserMessage(Res.string.goal_deleted, undo = { save { repository.restore(goalId) } }))
            } else {
                queue.reportFailure(outcome)
            }
        }
    }

    fun addLink(type: LinkType, targetId: String) = save { repository.addLink(goalId, type, targetId) }

    fun removeLink(link: GoalLink) {
        viewModelScope.launch {
            val outcome = repository.removeLink(link.id)
            if (outcome is Outcome.Success) {
                queue.send(
                    UserMessage(Res.string.link_removed, undo = { addLink(link.type, link.targetId) }),
                )
            } else {
                queue.reportFailure(outcome)
            }
        }
    }

    fun addMilestone(
        title: String,
        threshold: Double?,
        dueDate: LocalDate?,
        afterId: String? = null,
    ) = save { repository.addMilestone(goalId, title, threshold, dueDate, afterId) }

    fun toggleMilestone(milestone: Milestone) =
        save { repository.setMilestoneReached(milestone.id, milestone.reachedAt == null) }

    fun deleteMilestone(milestone: Milestone) {
        viewModelScope.launch {
            val outcome = repository.deleteMilestone(milestone.id)
            if (outcome is Outcome.Success) {
                queue.send(
                    UserMessage(
                        Res.string.milestone_deleted,
                        undo = { save { repository.restoreMilestone(milestone.id) } },
                    ),
                )
            } else {
                queue.reportFailure(outcome)
            }
        }
    }

    /** [amount] is in the goal's measure (minutes for time goals). */
    fun addEntry(day: LocalDate, amount: Double?, note: String): Boolean {
        if (amount == null || amount == 0.0) {
            queue.send(UserMessage(Res.string.entry_error))
            return false
        }
        save { repository.addEntry(goalId, day, amount, note) }
        return true
    }

    fun deleteEntry(entry: ManualEntry) {
        viewModelScope.launch {
            val outcome = repository.deleteEntry(entry.id)
            if (outcome is Outcome.Success) {
                queue.send(
                    UserMessage(Res.string.entry_deleted, undo = { save { repository.restoreEntry(entry.id) } }),
                )
            } else {
                queue.reportFailure(outcome)
            }
        }
    }

    internal fun save(write: suspend () -> Outcome<*>) {
        viewModelScope.launch { queue.reportFailure(write()) }
    }

    private fun <T> Flow<T>.stateIn(initial: T): StateFlow<T> =
        stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), initial)
}
