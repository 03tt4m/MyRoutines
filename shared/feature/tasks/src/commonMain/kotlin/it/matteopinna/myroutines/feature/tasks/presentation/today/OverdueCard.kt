package it.matteopinna.myroutines.feature.tasks.presentation.today

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import it.matteopinna.myroutines.designsystem.component.FilledTonalButton
import it.matteopinna.myroutines.designsystem.component.OutlinedButton
import it.matteopinna.myroutines.designsystem.component.TextButton
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.tasks.resources.Res
import it.matteopinna.myroutines.feature.tasks.resources.overdue_card_text
import it.matteopinna.myroutines.feature.tasks.resources.overdue_card_title
import it.matteopinna.myroutines.feature.tasks.resources.overdue_later
import it.matteopinna.myroutines.feature.tasks.resources.overdue_move_today
import it.matteopinna.myroutines.feature.tasks.resources.overdue_move_tomorrow
import org.jetbrains.compose.resources.stringResource

/** The replanning proposal for late tasks (spec §3 Overdue), shown when the policy asks for it. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun OverdueCard(
    count: Int,
    onMoveToday: () -> Unit,
    onMoveTomorrow: () -> Unit,
    onLater: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier =
            modifier
                .fillMaxWidth()
                .clip(MaterialTheme.shapes.medium)
                .background(MaterialTheme.colorScheme.surfaceContainerLow)
                .padding(AppTheme.spacing.cardPadding),
        verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.item),
    ) {
        Text(
            stringResource(Res.string.overdue_card_title, count),
            style = MaterialTheme.typography.titleMedium,
            color = AppTheme.semanticColors.negative,
        )
        Text(
            stringResource(Res.string.overdue_card_text),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
            FilledTonalButton(onClick = onMoveToday) { Text(stringResource(Res.string.overdue_move_today)) }
            OutlinedButton(onClick = onMoveTomorrow) { Text(stringResource(Res.string.overdue_move_tomorrow)) }
            TextButton(onClick = onLater) { Text(stringResource(Res.string.overdue_later)) }
        }
    }
}
