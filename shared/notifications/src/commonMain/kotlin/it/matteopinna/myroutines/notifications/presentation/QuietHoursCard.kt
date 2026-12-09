package it.matteopinna.myroutines.notifications.presentation

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import it.matteopinna.myroutines.designsystem.component.SectionCard
import it.matteopinna.myroutines.designsystem.component.TextButton
import it.matteopinna.myroutines.notifications.domain.QuietPeriod
import it.matteopinna.myroutines.notifications.resources.Res
import it.matteopinna.myroutines.notifications.resources.quiet_add
import it.matteopinna.myroutines.notifications.resources.save
import it.matteopinna.myroutines.notifications.resources.settings_quiet_hint
import org.jetbrains.compose.resources.stringResource

/** The periods in which only important reminders ring, with the button that adds one. */
@Composable
internal fun QuietHoursCard(
    periods: List<QuietPeriod>,
    viewModel: NotificationSettingsViewModel,
    onEdit: (QuietPeriod) -> Unit,
) {
    SectionCard {
        Text(
            stringResource(Res.string.settings_quiet_hint),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        periods.forEach { period ->
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(
                        MaterialTheme.shapes.small,
                    ).heightIn(min = 48.dp)
                    .clickable(role = Role.Button) {
                        onEdit(period)
                    },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(rangeLabel(period), style = MaterialTheme.typography.bodyLarge)
                    Text(
                        daysLabel(period.days),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(checked = period.enabled, onCheckedChange = { viewModel.save(period.copy(enabled = it)) {} })
            }
        }
        TextButton(onClick = { onEdit(QuietPeriod(id = "", startMinute = 22 * 60, endMinute = 7 * 60)) }) {
            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(stringResource(Res.string.quiet_add))
        }
    }
}
