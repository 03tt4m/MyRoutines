package it.matteopinna.myroutines.feature.routines.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import it.matteopinna.myroutines.designsystem.component.Button
import it.matteopinna.myroutines.designsystem.component.LayoutWidths
import it.matteopinna.myroutines.designsystem.component.ShowMessages
import it.matteopinna.myroutines.designsystem.component.TimelineSlot
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.routines.resources.Res
import it.matteopinna.myroutines.feature.routines.resources.resume_run
import it.matteopinna.myroutines.feature.routines.resources.today_now
import it.matteopinna.myroutines.feature.routines.resources.today_now_step
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

private const val MINUTES_PER_HOUR = 60

/** Today's routines as entries of the day schedule on Oggi: at their usual time, or last when they have none. */
@Composable
fun todayRoutineSlots(onOpenRun: (String) -> Unit, onOpenRoutines: () -> Unit): List<TimelineSlot> {
    val viewModel = koinViewModel<RoutinesViewModel>()
    val state by viewModel.state.collectAsStateWithLifecycle()
    ShowMessages(viewModel.messages)
    return state?.forToday.orEmpty().map { item ->
        val time = item.routine.preferredTime
        TimelineSlot("routine-${item.routine.id}", time?.let { it.hour * MINUTES_PER_HOUR + it.minute }) {
            RoutineCard(
                item = item,
                selected = false,
                onOpen = onOpenRoutines,
                onStart = { variant -> viewModel.start(item.routine, variant, onOpenRun) },
                onResume = { onOpenRun(it.id) },
                onSkip = { viewModel.skipToday(item.routine) },
                onTick = { viewModel.tick(item.routine, it) },
                showStreak = false,
            )
        }
    }
}

/** What is going on right now: the routine in progress, with a way back into it. Nothing when none is running. */
@Composable
fun TodayRoutineNow(onOpenRun: (String) -> Unit, modifier: Modifier = Modifier) {
    val viewModel = koinViewModel<RoutinesViewModel>()
    val state by viewModel.state.collectAsStateWithLifecycle()
    val running = state?.forToday.orEmpty().firstOrNull { it.active != null } ?: return
    val run = running.active ?: return
    val colors = MaterialTheme.colorScheme
    Column(
        modifier
            .widthIn(max = LayoutWidths.contentMax)
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .background(colors.surfaceContainerLow)
            .padding(AppTheme.spacing.cardPadding),
        verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.denseRowGap),
    ) {
        Text(stringResource(Res.string.today_now), style = MaterialTheme.typography.labelMedium, color = colors.primary)
        Text(running.routine.title, style = MaterialTheme.typography.titleMedium)
        Text(
            stringResource(Res.string.today_now_step, (run.doneCount + 1).coerceAtMost(run.stepCount), run.stepCount),
            style = MaterialTheme.typography.bodyMedium,
            color = colors.onSurfaceVariant,
        )
        Button(onClick = { onOpenRun(run.id) }) { Text(stringResource(Res.string.resume_run)) }
    }
}
