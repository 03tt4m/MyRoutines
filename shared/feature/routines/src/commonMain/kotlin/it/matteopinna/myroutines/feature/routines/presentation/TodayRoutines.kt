package it.matteopinna.myroutines.feature.routines.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import it.matteopinna.myroutines.designsystem.component.LayoutWidths
import it.matteopinna.myroutines.designsystem.component.SectionHeader
import it.matteopinna.myroutines.designsystem.component.ShowMessages
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.routines.resources.Res
import it.matteopinna.myroutines.feature.routines.resources.today_routines
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

/**
 * The routines planned today or in progress, for the Oggi page. Starting or resuming one opens its
 * run through [onOpenRun]; the card itself opens the Routine section through [onOpenRoutines].
 */
@Composable
fun TodayRoutines(
    onOpenRun: (String) -> Unit,
    onOpenRoutines: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val viewModel = koinViewModel<RoutinesViewModel>()
    val state by viewModel.state.collectAsStateWithLifecycle()
    ShowMessages(viewModel.messages)
    val items = state?.forToday.orEmpty()
    if (items.isEmpty()) return
    Column(
        modifier.widthIn(max = LayoutWidths.contentMax),
        verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.item),
    ) {
        SectionHeader(stringResource(Res.string.today_routines))
        items.forEach { item ->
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
