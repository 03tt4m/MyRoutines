package it.matteopinna.myroutines.feature.routines.presentation

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import it.matteopinna.myroutines.core.time.ZoneProvider
import it.matteopinna.myroutines.core.time.today
import it.matteopinna.myroutines.designsystem.component.DatePickDialog
import it.matteopinna.myroutines.designsystem.component.HistoryDialog
import it.matteopinna.myroutines.designsystem.component.MessageQueue
import it.matteopinna.myroutines.designsystem.component.ShowMessages
import it.matteopinna.myroutines.designsystem.component.TextButton
import it.matteopinna.myroutines.feature.routines.domain.Routine
import it.matteopinna.myroutines.feature.routines.domain.RoutineInsights
import it.matteopinna.myroutines.feature.routines.domain.RoutineRepository
import it.matteopinna.myroutines.feature.routines.domain.RoutineRun
import it.matteopinna.myroutines.feature.routines.domain.RoutineStats
import it.matteopinna.myroutines.feature.routines.domain.RunRepository
import it.matteopinna.myroutines.feature.routines.domain.Streak
import it.matteopinna.myroutines.feature.routines.domain.Streaks
import it.matteopinna.myroutines.feature.routines.resources.Res
import it.matteopinna.myroutines.feature.routines.resources.close
import it.matteopinna.myroutines.feature.routines.resources.history_add
import it.matteopinna.myroutines.feature.routines.resources.history_empty
import it.matteopinna.myroutines.feature.routines.resources.history_title
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf
import kotlin.time.Clock

private const val STOP_TIMEOUT_MS = 5_000L

/** Runs kept on screen; older ones stay in the Activity Ledger and in the backup. */
private const val HISTORY_RUNS = 200L

data class RoutineHistoryState(
    val routine: Routine,
    val runs: List<RoutineRun>,
    val stats: RoutineStats,
    val streak: Streak,
    val today: LocalDate,
)

/** Spec §4 Instance/history and routine metrics, for one routine. */
class RoutineHistoryViewModel(
    private val routineId: String,
    routines: RoutineRepository,
    private val runs: RunRepository,
    clock: Clock,
    private val zones: ZoneProvider,
) : ViewModel() {
    private val queue = MessageQueue()
    val messages = queue.messages

    private val today = clock.today(zones.current())

    val state: StateFlow<RoutineHistoryState?> =
        combine(routines.observe(routineId), runs.observeHistory(routineId, HISTORY_RUNS)) { routine, history ->
            routine?.let {
                RoutineHistoryState(
                    routine = it,
                    runs = history,
                    stats = RoutineInsights.stats(it, history, today),
                    streak = Streaks.of(it, history, today),
                    today = today,
                )
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), null)

    /** Adds a day on which the routine was done. */
    fun addDay(day: LocalDate) = viewModelScope.launch { queue.reportFailure(runs.recordDone(routineId, day)) }
}

@Composable
private fun historyViewModel(routineId: String): RoutineHistoryViewModel =
    koinViewModel<RoutineHistoryViewModel>(key = "routine-history-$routineId") { parametersOf(routineId) }

/** Rate, streak and usual duration, on the overview of the routine. */
@Composable
internal fun RoutineFigures(routineId: String) {
    val loaded by historyViewModel(routineId).state.collectAsStateWithLifecycle()
    loaded?.let { Metrics(it) }
}

/** The runs of the routine, newest first; a run opens from its line, and a day done can be added. */
@Composable
internal fun RoutineHistoryDialog(routineId: String, onDismiss: () -> Unit, onOpenRun: (String) -> Unit) {
    val viewModel = historyViewModel(routineId)
    val loaded by viewModel.state.collectAsStateWithLifecycle()
    var adding by remember { mutableStateOf(false) }
    ShowMessages(viewModel.messages)
    val state = loaded ?: return
    val zone = koinInject<ZoneProvider>().current()
    HistoryDialog(
        title = stringResource(Res.string.history_title, state.routine.title),
        lines = state.runs.map { run -> runLine(run, state.routine, state.today, zone) { onOpenRun(run.id) } },
        emptyText = stringResource(Res.string.history_empty),
        closeLabel = stringResource(Res.string.close),
        onDismiss = onDismiss,
        action = { TextButton(onClick = { adding = true }) { Text(stringResource(Res.string.history_add)) } },
    )
    if (adding) {
        DatePickDialog(state.today, onDismiss = { adding = false }) {
            adding = false
            viewModel.addDay(it)
        }
    }
}
