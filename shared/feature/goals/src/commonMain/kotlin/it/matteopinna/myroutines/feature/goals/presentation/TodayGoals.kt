package it.matteopinna.myroutines.feature.goals.presentation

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
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.goals.domain.TodayGoals
import it.matteopinna.myroutines.feature.goals.resources.Res
import it.matteopinna.myroutines.feature.goals.resources.today_goals
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

/** Goals that need attention today and the daily ones, for the Oggi page. A card opens the Obiettivi section. */
@Composable
fun TodayGoals(
    onOpenGoals: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val viewModel = koinViewModel<GoalsViewModel>()
    val state by viewModel.state.collectAsStateWithLifecycle()
    val current = state ?: return
    val items = TodayGoals.pick(current.open)
    if (items.isEmpty()) return
    Column(
        modifier.widthIn(max = LayoutWidths.contentMax),
        verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.item),
    ) {
        SectionHeader(stringResource(Res.string.today_goals))
        items.forEach { GoalRow(it, selected = false, today = current.today, onOpen = onOpenGoals) }
    }
}
