package it.matteopinna.myroutines.feature.routines.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import it.matteopinna.myroutines.core.error.AppError
import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.core.time.ZoneProvider
import it.matteopinna.myroutines.core.time.today
import it.matteopinna.myroutines.designsystem.component.MessageQueue
import it.matteopinna.myroutines.designsystem.component.UserMessage
import it.matteopinna.myroutines.feature.routines.domain.LinkedSteps
import it.matteopinna.myroutines.feature.routines.domain.Routine
import it.matteopinna.myroutines.feature.routines.domain.RoutineInsights
import it.matteopinna.myroutines.feature.routines.domain.RoutineRepository
import it.matteopinna.myroutines.feature.routines.domain.RoutineRun
import it.matteopinna.myroutines.feature.routines.domain.RunRepository
import it.matteopinna.myroutines.feature.routines.domain.RunState
import it.matteopinna.myroutines.feature.routines.domain.Streak
import it.matteopinna.myroutines.feature.routines.domain.Streaks
import it.matteopinna.myroutines.feature.routines.domain.Variant
import it.matteopinna.myroutines.feature.routines.resources.Res
import it.matteopinna.myroutines.feature.routines.resources.already_running
import it.matteopinna.myroutines.feature.routines.resources.routine_deleted
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus
import kotlin.time.Clock

private const val STOP_TIMEOUT_MS = 5_000L

/** Streaks look back this far; older runs stay in the history but do not change the numbers shown. */
private const val HISTORY_DAYS = 400

data class RoutineItem(
    val routine: Routine,
    val active: RoutineRun?,
    /** The best outcome today, if the routine was already run or skipped. */
    val todayState: RunState?,
    val plannedToday: Boolean,
    val streak: Streak,
    /** Median minutes of the last completed runs of the usual variant, once there are enough. */
    val usualMinutes: Int? = null,
    /** A linked copy whose source changed and is waiting for an answer (ADR 0022). */
    val sourceChanged: Boolean = false,
)

data class RoutinesUiState(
    val today: LocalDate,
    val items: List<RoutineItem>,
) {
    /** For Oggi: what is planned today or already in progress, in order of time. */
    val forToday: List<RoutineItem> get() = items.filter { it.plannedToday || it.active != null }
}

class RoutinesViewModel(
    private val routines: RoutineRepository,
    private val runs: RunRepository,
    private val clock: Clock,
    private val zones: ZoneProvider,
) : ViewModel() {
    private val queue = MessageQueue()
    val messages = queue.messages
    private val today = clock.today(zones.current())

    val state: StateFlow<RoutinesUiState?> =
        combine(
            routines.observeAll(),
            runs.observeActive(),
            runs.observeSince(today.minus(DatePeriod(days = HISTORY_DAYS))),
        ) { all, active, history ->
            val byRoutine = history.groupBy { it.routineId }
            RoutinesUiState(
                today = today,
                items =
                    all.map { routine ->
                        val past = byRoutine[routine.id].orEmpty()
                        RoutineItem(
                            routine = routine,
                            active = active.firstOrNull { it.routineId == routine.id },
                            todayState = Streaks.dayOutcomes(past)[today],
                            plannedToday = routine.isPlannedOn(today),
                            streak = Streaks.of(routine, past, today),
                            usualMinutes = RoutineInsights.usualMinutes(past, routine.defaultVariant),
                            sourceChanged =
                                all
                                    .firstOrNull { it.id == routine.link?.sourceId }
                                    ?.let { LinkedSteps.isPending(it, routine) } == true,
                        )
                    },
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), null)

    fun start(routine: Routine, variant: Variant, onStarted: (String) -> Unit) =
        viewModelScope.launch {
            when (val outcome = runs.start(routine.id, variant)) {
                is Outcome.Success -> {
                    onStarted(outcome.value)
                }

                is Outcome.Failure -> {
                    if (outcome.error is AppError.Conflict) {
                        queue.send(UserMessage(Res.string.already_running))
                    } else {
                        queue.reportFailure(outcome)
                    }
                }
            }
        }

    fun skipToday(routine: Routine) = viewModelScope.launch { queue.reportFailure(runs.skipToday(routine.id)) }

    fun tick(routine: Routine, done: Boolean) =
        viewModelScope.launch {
            val outcome = if (done) runs.recordDone(routine.id, today) else runs.undoToday(routine.id)
            queue.reportFailure(outcome)
        }

    fun delete(routine: Routine) =
        viewModelScope.launch {
            val outcome = routines.delete(routine.id)
            if (outcome is Outcome.Success) {
                queue.send(
                    UserMessage(Res.string.routine_deleted),
                )
            } else {
                queue.reportFailure(outcome)
            }
        }
}
