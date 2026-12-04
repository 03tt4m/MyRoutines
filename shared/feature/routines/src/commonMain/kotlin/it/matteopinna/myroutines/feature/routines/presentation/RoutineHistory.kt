package it.matteopinna.myroutines.feature.routines.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import it.matteopinna.myroutines.core.time.ZoneProvider
import it.matteopinna.myroutines.core.time.shortDateLabel
import it.matteopinna.myroutines.core.time.today
import it.matteopinna.myroutines.designsystem.component.EmptyState
import it.matteopinna.myroutines.designsystem.component.SectionHeader
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.routines.domain.Routine
import it.matteopinna.myroutines.feature.routines.domain.RoutineInsights
import it.matteopinna.myroutines.feature.routines.domain.RoutineRepository
import it.matteopinna.myroutines.feature.routines.domain.RoutineRun
import it.matteopinna.myroutines.feature.routines.domain.RoutineStats
import it.matteopinna.myroutines.feature.routines.domain.RunRepository
import it.matteopinna.myroutines.feature.routines.domain.RunSource
import it.matteopinna.myroutines.feature.routines.domain.Streak
import it.matteopinna.myroutines.feature.routines.domain.Streaks
import it.matteopinna.myroutines.feature.routines.domain.Variant
import it.matteopinna.myroutines.feature.routines.resources.Res
import it.matteopinna.myroutines.feature.routines.resources.close
import it.matteopinna.myroutines.feature.routines.resources.history_duration
import it.matteopinna.myroutines.feature.routines.resources.history_duration_none
import it.matteopinna.myroutines.feature.routines.resources.history_empty
import it.matteopinna.myroutines.feature.routines.resources.history_interruptions
import it.matteopinna.myroutines.feature.routines.resources.history_interruptions_value
import it.matteopinna.myroutines.feature.routines.resources.history_rate
import it.matteopinna.myroutines.feature.routines.resources.history_rate_none
import it.matteopinna.myroutines.feature.routines.resources.history_rate_value
import it.matteopinna.myroutines.feature.routines.resources.history_runs
import it.matteopinna.myroutines.feature.routines.resources.history_spontaneous
import it.matteopinna.myroutines.feature.routines.resources.history_steps
import it.matteopinna.myroutines.feature.routines.resources.history_streak
import it.matteopinna.myroutines.feature.routines.resources.history_streak_value
import it.matteopinna.myroutines.feature.routines.resources.history_title
import it.matteopinna.myroutines.feature.routines.resources.history_variants
import it.matteopinna.myroutines.feature.routines.resources.streak_this_week
import it.matteopinna.myroutines.feature.routines.resources.streak_weeks
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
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
    routineId: String,
    routines: RoutineRepository,
    runs: RunRepository,
    clock: Clock,
    private val zones: ZoneProvider,
) : ViewModel() {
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
}

@Composable
internal fun RoutineHistory(routineId: String, onClose: () -> Unit, onOpenRun: (String) -> Unit) {
    val viewModel =
        koinViewModel<RoutineHistoryViewModel>(key = "routine-history-$routineId") { parametersOf(routineId) }
    val loaded by viewModel.state.collectAsStateWithLifecycle()
    val spacing = AppTheme.spacing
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
        if (state.runs.isEmpty()) item { EmptyState(stringResource(Res.string.history_empty)) }
        items(state.runs, key = { it.id }) { run -> RunRow(run, state.today) { onOpenRun(run.id) } }
        item { Spacer(Modifier.height(48.dp)) }
    }
}

@Composable
private fun Metrics(state: RoutineHistoryState) {
    val stats = state.stats
    val streak = state.streak
    Column(
        Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .padding(AppTheme.spacing.cardPadding),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        val rate = stats.ratePercent
        Metric(
            stringResource(Res.string.history_rate),
            if (rate == null) {
                stringResource(Res.string.history_rate_none)
            } else {
                stringResource(Res.string.history_rate_value, rate, stats.doneDays, stats.plannedDays)
            },
        )
        if (state.routine.schedule.isScheduled) {
            Metric(
                stringResource(Res.string.history_streak),
                stringResource(Res.string.history_streak_value, streak.current, streak.best),
            )
        }
        state.routine.streakRules.weeklyTarget?.let { target ->
            Metric(
                stringResource(Res.string.streak_this_week, streak.thisWeek, target),
                stringResource(Res.string.streak_weeks, streak.weeksInARow),
            )
        }
        Metric(
            stringResource(Res.string.history_duration),
            stats.averageMinutes?.let(::minutesText) ?: stringResource(Res.string.history_duration_none),
        )
        Metric(
            stringResource(Res.string.history_interruptions),
            stringResource(Res.string.history_interruptions_value, stats.interruptions),
        )
        if (stats.variants.isNotEmpty()) {
            val names = Variant.entries.associateWith { stringResource(it.label()) }
            Metric(
                stringResource(Res.string.history_variants),
                stats.variants.entries
                    .sortedByDescending { it.value }
                    .joinToString(", ") { (variant, count) -> "${names.getValue(variant)} $count" },
            )
        }
    }
}

@Composable
private fun Metric(label: String, value: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Text(value, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun RunRow(run: RoutineRun, today: LocalDate, onOpen: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Column(
        Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .background(colors.surfaceContainerLow)
            .clickable(onClick = onOpen)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(
            shortDateLabel(run.day, today) + " · " + stringResource(run.state.label()),
            style = MaterialTheme.typography.titleSmall,
        )
        val details =
            buildList {
                add(stringResource(run.variant.label()))
                run.endedAt?.let { add(clockText(run.activeTimeAt(it))) }
                if (run.stepCount > 0) add(stringResource(Res.string.history_steps, run.doneCount, run.stepCount))
                if (run.source == RunSource.SPONTANEOUS) add(stringResource(Res.string.history_spontaneous))
            }
        Text(details.joinToString(" · "), style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
        if (run.notes.isNotBlank()) {
            Text(run.notes, style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant, maxLines = 2)
        }
    }
}
