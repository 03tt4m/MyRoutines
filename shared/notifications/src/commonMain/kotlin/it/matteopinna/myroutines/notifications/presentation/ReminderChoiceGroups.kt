package it.matteopinna.myroutines.notifications.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import it.matteopinna.myroutines.designsystem.component.FilterChip
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.notifications.data.OverdueNotificationMode
import it.matteopinna.myroutines.notifications.data.ReminderPreferences
import it.matteopinna.myroutines.notifications.domain.ReminderLabels
import it.matteopinna.myroutines.notifications.resources.Res
import it.matteopinna.myroutines.notifications.resources.settings_event_default
import it.matteopinna.myroutines.notifications.resources.settings_none
import it.matteopinna.myroutines.notifications.resources.settings_overdue_format
import it.matteopinna.myroutines.notifications.resources.settings_overdue_individual
import it.matteopinna.myroutines.notifications.resources.settings_overdue_summary
import it.matteopinna.myroutines.notifications.resources.settings_snooze
import org.jetbrains.compose.resources.stringResource

/** Format of the overdue notice, snooze length and the default of new events. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ReminderChoiceGroups(
    preferences: ReminderPreferences,
    viewModel: NotificationSettingsViewModel,
) {
    Column(verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
        Text(stringResource(Res.string.settings_overdue_format), style = MaterialTheme.typography.bodyLarge)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
            OverdueNotificationMode.entries.forEach { mode ->
                FilterChip(
                    shape = MaterialTheme.shapes.small,
                    selected = preferences.overdueMode == mode,
                    onClick = { viewModel.setOverdueMode(mode) },
                    label = {
                        val label =
                            if (mode == OverdueNotificationMode.SUMMARY) {
                                Res.string.settings_overdue_summary
                            } else {
                                Res.string.settings_overdue_individual
                            }
                        Text(stringResource(label))
                    },
                )
            }
        }
    }
    Column(verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
        Text(stringResource(Res.string.settings_snooze), style = MaterialTheme.typography.bodyLarge)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
            ReminderPreferences.SNOOZE_CHOICES.forEach { minutes ->
                FilterChip(
                    shape = MaterialTheme.shapes.small,
                    selected = preferences.snoozeMinutes == minutes,
                    onClick = { viewModel.setSnoozeMinutes(minutes) },
                    label = { Text(ReminderLabels.duration(minutes)) },
                )
            }
        }
    }
    Column(verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
        Text(stringResource(Res.string.settings_event_default), style = MaterialTheme.typography.bodyLarge)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
            ReminderPreferences.EVENT_DEFAULT_CHOICES.forEach { minutes ->
                FilterChip(
                    shape = MaterialTheme.shapes.small,
                    selected = preferences.eventDefaultMinutes == minutes,
                    onClick = { viewModel.setEventDefault(minutes) },
                    label = {
                        Text(
                            when (minutes) {
                                null -> stringResource(Res.string.settings_none)
                                0 -> "All'inizio"
                                else -> ReminderLabels.duration(minutes) + " prima"
                            },
                        )
                    },
                )
            }
        }
    }
}
