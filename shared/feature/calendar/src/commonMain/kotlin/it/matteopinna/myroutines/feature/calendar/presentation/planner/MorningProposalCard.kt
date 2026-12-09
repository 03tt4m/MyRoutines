package it.matteopinna.myroutines.feature.calendar.presentation.planner

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import it.matteopinna.myroutines.designsystem.component.TextButton
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.calendar.resources.Res
import it.matteopinna.myroutines.feature.calendar.resources.planner_morning_apply
import it.matteopinna.myroutines.feature.calendar.resources.planner_morning_body
import it.matteopinna.myroutines.feature.calendar.resources.planner_morning_title
import it.matteopinna.myroutines.feature.calendar.resources.planner_replan_later
import org.jetbrains.compose.resources.stringResource

/** The once-a-day offer of today's plan (spec §7): nothing is written unless the user applies it. */
@Composable
internal fun MorningProposalCard(blocks: Int, duration: String, onApply: () -> Unit, onDismiss: () -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .padding(top = 8.dp)
            .clip(MaterialTheme.shapes.medium)
            .background(MaterialTheme.colorScheme.secondaryContainer)
            .padding(AppTheme.spacing.cardPadding),
        verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.item),
    ) {
        Text(
            stringResource(Res.string.planner_morning_title),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSecondaryContainer,
        )
        Text(
            stringResource(Res.string.planner_morning_body, blocks, duration),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSecondaryContainer,
        )
        Row(
            horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Button(onClick = onApply) { Text(stringResource(Res.string.planner_morning_apply)) }
            TextButton(onClick = onDismiss) { Text(stringResource(Res.string.planner_replan_later)) }
        }
    }
}
