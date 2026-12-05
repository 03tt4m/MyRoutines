package it.matteopinna.myroutines.feature.tasks.presentation.editor

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import it.matteopinna.myroutines.designsystem.component.SectionHeader
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.tasks.domain.StateHistoryEntry
import it.matteopinna.myroutines.feature.tasks.resources.Res
import it.matteopinna.myroutines.feature.tasks.resources.state_TODO
import it.matteopinna.myroutines.feature.tasks.resources.state_history_change
import it.matteopinna.myroutines.feature.tasks.resources.state_history_reason
import it.matteopinna.myroutines.feature.tasks.resources.state_history_title
import org.jetbrains.compose.resources.stringResource

/** State transitions of the task, oldest first, with the optional reason (spec §3 States). */
@Composable
internal fun StateHistorySection(history: List<StateHistoryEntry>) {
    if (history.isEmpty()) return
    Column(verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
        SectionHeader(stringResource(Res.string.state_history_title))
        history.forEach { entry ->
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    stringResource(
                        Res.string.state_history_change,
                        stringResource(entry.fromState?.label() ?: Res.string.state_TODO),
                        stringResource(entry.toState.label()),
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                )
                entry.reason?.let { reason ->
                    Text(
                        stringResource(Res.string.state_history_reason, reason),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}
