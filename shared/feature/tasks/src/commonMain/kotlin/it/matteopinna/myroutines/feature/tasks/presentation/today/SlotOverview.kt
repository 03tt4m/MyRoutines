package it.matteopinna.myroutines.feature.tasks.presentation.today

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import it.matteopinna.myroutines.designsystem.component.SlotSummary
import it.matteopinna.myroutines.designsystem.component.TextButton
import it.matteopinna.myroutines.designsystem.component.formatMinuteOfDay
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.tasks.presentation.editor.EditorCard
import it.matteopinna.myroutines.feature.tasks.resources.Res
import it.matteopinna.myroutines.feature.tasks.resources.close
import it.matteopinna.myroutines.feature.tasks.resources.today_detail
import org.jetbrains.compose.resources.stringResource

/** The facts of the selected entry, with the way to its page in Attività or in Calendario. */
@Composable
internal fun SlotOverview(summary: SlotSummary, onClose: () -> Unit) {
    EditorCard { SlotOverviewContent(summary, onClose) }
}

@Composable
internal fun SlotOverviewContent(summary: SlotSummary, onClose: () -> Unit, modifier: Modifier = Modifier) {
    Column(modifier.padding(vertical = 4.dp), verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
        Text(summary.title, style = MaterialTheme.typography.titleLarge)
        summary.startMinute?.let { start ->
            val end = summary.endMinute?.let { "–" + formatMinuteOfDay(it % MINUTES_PER_DAY) }.orEmpty()
            Text(formatMinuteOfDay(start) + end, style = MaterialTheme.typography.titleMedium)
        }
        summary.details.forEach { Text(it, style = MaterialTheme.typography.bodyMedium) }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            TextButton(onClick = onClose) { Text(stringResource(Res.string.close)) }
            TextButton(onClick = summary.open) { Text(stringResource(Res.string.today_detail)) }
        }
    }
}

private const val MINUTES_PER_DAY = 24 * 60
