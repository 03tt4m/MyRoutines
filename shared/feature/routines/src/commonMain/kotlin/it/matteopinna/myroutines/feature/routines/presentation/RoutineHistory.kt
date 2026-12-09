package it.matteopinna.myroutines.feature.routines.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import it.matteopinna.myroutines.core.time.ZoneProvider
import it.matteopinna.myroutines.core.time.today
import it.matteopinna.myroutines.designsystem.component.DatePickDialog
import it.matteopinna.myroutines.designsystem.component.EmptyState
import it.matteopinna.myroutines.designsystem.component.MessageQueue
import it.matteopinna.myroutines.designsystem.component.OutlinedButton
import it.matteopinna.myroutines.designsystem.component.SectionHeader
import it.matteopinna.myroutines.designsystem.component.ShowMessages
import it.matteopinna.myroutines.designsystem.theme.AppTheme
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
import it.matteopinna.myroutines.feature.routines.resources.history_runs
import it.matteopinna.myroutines.feature.routines.resources.history_title
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.stringResource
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
internal fun RoutineHistory(routineId: String, onClose: () -> Unit, onOpenRun: (String) -> Unit) {
    val viewModel =
        koinViewModel<RoutineHistoryViewModel>(key = "routine-history-$routineId") { parametersOf(routineId) }
    val loaded by viewModel.state.collectAsStateWithLifecycle()
    val spacing = AppTheme.spacing
    var adding by remember { mutableStateOf(false) }
    ShowMessages(viewModel.messages)
    LazyColumn(
        Modifier
            .fillMaxSize()
            .padding(horizontal = spacing.pageHorizontal)
            .widthIn(max = 760.dp),
        verticalArrangement = Arrangement.spacedBy(spacing.cardGap),
    ) {
        item {
            Row(Modifier.padding(top = spacing.pageTop), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onClose) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(Res.string.close))
                }
                Text(
                    stringResource(Res.string.history_title, loaded?.routine?.title.orEmpty()),
                    style = MaterialTheme.typography.titleLarge,
                )
            }
        }
        val state = loaded ?: return@LazyColumn
        item { Metrics(state) }
        item { SectionHeader(stringResource(Res.string.history_runs)) }
        item { OutlinedButton(onClick = { adding = true }) { Text(stringResource(Res.string.history_add)) } }
        if (state.runs.isEmpty()) item { EmptyState(stringResource(Res.string.history_empty)) }
        items(state.runs, key = { it.id }) { run -> RunRow(run, state.routine, state.today) { onOpenRun(run.id) } }
        item { Spacer(Modifier.height(48.dp)) }
    }
    val today = loaded?.today
    if (adding && today != null) {
        DatePickDialog(today, onDismiss = { adding = false }) {
            adding = false
            viewModel.addDay(it)
        }
    }
}
