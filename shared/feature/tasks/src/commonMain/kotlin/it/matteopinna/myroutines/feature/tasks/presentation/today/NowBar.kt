package it.matteopinna.myroutines.feature.tasks.presentation.today

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import it.matteopinna.myroutines.designsystem.component.LayoutWidths
import it.matteopinna.myroutines.designsystem.component.SlotSummary
import it.matteopinna.myroutines.designsystem.component.formatMinuteOfDay
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.tasks.resources.Res
import it.matteopinna.myroutines.feature.tasks.resources.today_next
import it.matteopinna.myroutines.feature.tasks.resources.today_now
import it.matteopinna.myroutines.feature.tasks.resources.today_now_free
import org.jetbrains.compose.resources.stringResource

/** The "ADESSO" strip: what is planned at this moment, or what comes next. */
@Composable
internal fun NowBar(schedule: NowSchedule, onTap: (SlotSummary) -> Unit) {
    Surface(
        modifier = Modifier.widthIn(max = LayoutWidths.contentMax).fillMaxWidth(),
        color = MaterialTheme.colorScheme.primaryContainer,
        shape = MaterialTheme.shapes.medium,
    ) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
            Text(stringResource(Res.string.today_now), style = MaterialTheme.typography.labelMedium)
            schedule.current.forEach { entry ->
                Text(
                    entry.title,
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.fillMaxWidth().clickable(role = Role.Button) { onTap(entry) },
                )
            }
            val next = schedule.next
            val start = next?.startMinute
            if (next != null && start != null) {
                Text(
                    stringResource(Res.string.today_next, next.title, formatMinuteOfDay(start)),
                    style = MaterialTheme.typography.bodyMedium,
                )
            } else if (schedule.current.isEmpty()) {
                Text(stringResource(Res.string.today_now_free), style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

/** The horizontal line that marks the present moment inside the schedule. */
@Composable
internal fun NowLine(nowMinute: Int) {
    Row(
        Modifier.widthIn(max = LayoutWidths.contentMax).fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            formatMinuteOfDay(nowMinute),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(end = AppTheme.spacing.item),
        )
        HorizontalDivider(Modifier.weight(1f), thickness = 2.dp, color = MaterialTheme.colorScheme.primary)
    }
}
