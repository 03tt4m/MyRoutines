package it.matteopinna.myroutines.feature.goals.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import it.matteopinna.myroutines.core.time.ZoneProvider
import it.matteopinna.myroutines.core.time.today
import it.matteopinna.myroutines.feature.goals.domain.GoalEvaluator
import it.matteopinna.myroutines.feature.goals.domain.GoalKind
import it.matteopinna.myroutines.feature.goals.domain.GoalRepository
import it.matteopinna.myroutines.feature.goals.domain.GoalState
import it.matteopinna.myroutines.feature.goals.domain.GoalStatus
import it.matteopinna.myroutines.feature.goals.domain.RiskLevel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.datetime.LocalDate
import kotlin.time.Clock

private const val RANK_FINE = 3
private const val RANK_DONE = 4
private const val RANK_INACTIVE = 5

internal const val STOP_TIMEOUT_MS = 5_000L

data class GoalsUiState(
    val open: List<GoalStatus>,
    val closed: List<GoalStatus>,
    val today: LocalDate,
)

/** Open goals first the ones that need attention, so a glance tells what to look at. */
class GoalsViewModel(
    repository: GoalRepository,
    clock: Clock,
    private val zones: ZoneProvider,
) : ViewModel() {
    val state: StateFlow<GoalsUiState?> =
        repository
            .observeAll(zones.current())
            .map { all ->
                val today = clock.today(zones.current())
                // Subgoals show inside their compound goal; one whose parent is gone shows on its own.
                val compounds = all.filter { it.goal.kind == GoalKind.COMPOUND }.mapTo(mutableSetOf()) { it.goal.id }
                val statuses =
                    all.filter { it.goal.parentId !in compounds }.map { GoalEvaluator.evaluate(it, today) }
                val (open, closed) = statuses.partition { it.goal.state.isOpen }
                GoalsUiState(
                    open =
                        open.sortedWith(
                            compareBy({ it.goal.state != GoalState.ACTIVE }, { urgency(it.risk.level) }),
                        ),
                    closed = closed,
                    today = today,
                )
            }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), null)

    private fun urgency(level: RiskLevel): Int =
        when (level) {
            RiskLevel.OFF_TRACK -> 0
            RiskLevel.AT_RISK -> 1
            RiskLevel.NO_DATA -> 2
            RiskLevel.TOO_EARLY, RiskLevel.ON_TRACK, RiskLevel.OPEN_ENDED -> RANK_FINE
            RiskLevel.DONE -> RANK_DONE
            RiskLevel.INACTIVE -> RANK_INACTIVE
        }
}
