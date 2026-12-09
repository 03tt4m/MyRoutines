package it.matteopinna.myroutines.notifications.presentation

import androidx.compose.foundation.layout.Row
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import it.matteopinna.myroutines.designsystem.component.SectionCard
import it.matteopinna.myroutines.designsystem.component.TextButton
import it.matteopinna.myroutines.notifications.data.ReminderPreferences
import it.matteopinna.myroutines.notifications.domain.ReminderLabels
import it.matteopinna.myroutines.notifications.resources.Res
import it.matteopinna.myroutines.notifications.resources.settings_default_time
import it.matteopinna.myroutines.notifications.resources.settings_default_time_hint
import it.matteopinna.myroutines.notifications.resources.settings_enabled
import it.matteopinna.myroutines.notifications.resources.settings_enabled_hint
import it.matteopinna.myroutines.notifications.resources.settings_overdue
import it.matteopinna.myroutines.notifications.resources.settings_overdue_hint
import org.jetbrains.compose.resources.stringResource

/** What rings by default on this device. */
@Composable
internal fun DefaultRemindersCard(
    preferences: ReminderPreferences,
    viewModel: NotificationSettingsViewModel,
    onPickDefault: () -> Unit,
    onPickOverdue: () -> Unit,
) {
    SectionCard {
        SettingRow(stringResource(Res.string.settings_enabled), stringResource(Res.string.settings_enabled_hint)) {
            Switch(checked = preferences.enabled, onCheckedChange = { viewModel.setEnabled(it) })
        }
        SettingRow(
            stringResource(Res.string.settings_default_time),
            stringResource(Res.string.settings_default_time_hint),
        ) {
            TextButton(
                onClick = { onPickDefault() },
            ) { Text(ReminderLabels.clock(preferences.defaultMinute)) }
        }
        SettingRow(
            stringResource(Res.string.settings_overdue),
            stringResource(Res.string.settings_overdue_hint),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                preferences.overdueMinute?.let { minute ->
                    TextButton(onClick = { onPickOverdue() }) { Text(ReminderLabels.clock(minute)) }
                }
                Switch(
                    checked = preferences.overdueMinute != null,
                    onCheckedChange = { on ->
                        viewModel.setOverdueMinute(if (on) preferences.defaultMinute else null)
                    },
                )
            }
        }
        ReminderChoiceGroups(preferences, viewModel)
    }
}
