package it.matteopinna.myroutines.feature.calendar.presentation.review

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import it.matteopinna.myroutines.designsystem.component.Button
import it.matteopinna.myroutines.designsystem.component.OutlinedButton
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.calendar.resources.Res
import it.matteopinna.myroutines.feature.calendar.resources.week_apply
import it.matteopinna.myroutines.feature.calendar.resources.week_discard
import it.matteopinna.myroutines.feature.calendar.resources.week_past
import it.matteopinna.myroutines.feature.calendar.resources.week_proposal
import org.jetbrains.compose.resources.stringResource

/** The notice over the days: a proposal to review, or a week already gone. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ProposalBar(state: WeekPlanUiState, viewModel: WeekPlanViewModel) {
    if (state.canPlan && !state.hasProposal) return
    val accent =
        if (state.hasProposal) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
    FlowRow(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp)
            .clip(MaterialTheme.shapes.medium)
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .border(1.dp, accent, MaterialTheme.shapes.medium)
            .padding(AppTheme.spacing.cardPadding),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.item),
        itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        if (!state.canPlan) {
            Text(stringResource(Res.string.week_past), style = MaterialTheme.typography.bodyLarge)
        } else {
            val count = state.days.sumOf { day -> day.tasks.count { it.proposed } }
            Text(stringResource(Res.string.week_proposal, count), style = MaterialTheme.typography.bodyLarge)
            Row(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
                Button(onClick = viewModel::applyProposal) { Text(stringResource(Res.string.week_apply)) }
                OutlinedButton(onClick = viewModel::discardProposal) { Text(stringResource(Res.string.week_discard)) }
            }
        }
    }
}
