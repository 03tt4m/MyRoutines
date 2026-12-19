package it.matteopinna.myroutines.notifications.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import it.matteopinna.myroutines.core.time.minuteOfDay
import it.matteopinna.myroutines.designsystem.component.LayoutWidths
import it.matteopinna.myroutines.designsystem.component.ShowMessages
import it.matteopinna.myroutines.designsystem.component.TimePickDialog
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.notifications.domain.QuietPeriod
import it.matteopinna.myroutines.notifications.domain.timeOfDay
import it.matteopinna.myroutines.notifications.resources.Res
import it.matteopinna.myroutines.notifications.resources.auto_title
import it.matteopinna.myroutines.notifications.resources.delete
import it.matteopinna.myroutines.notifications.resources.quiet_delete_text
import it.matteopinna.myroutines.notifications.resources.quiet_delete_title
import it.matteopinna.myroutines.notifications.resources.save
import it.matteopinna.myroutines.notifications.resources.settings_default_time
import it.matteopinna.myroutines.notifications.resources.settings_overdue
import it.matteopinna.myroutines.notifications.resources.settings_quiet
import it.matteopinna.myroutines.notifications.resources.settings_reminders
import kotlinx.datetime.LocalTime
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

/** Settings, "Promemoria e notifiche": what rings on this device, and the quiet hours. */
@Composable
fun NotificationSettingsSection(modifier: Modifier = Modifier) {
    val viewModel = koinViewModel<NotificationSettingsViewModel>()
    val preferences by viewModel.preferences.collectAsStateWithLifecycle()
    val periods by viewModel.periods.collectAsStateWithLifecycle()
    ShowMessages(viewModel.messages)
    var pickingDefault by rememberSaveable { mutableStateOf(false) }
    var pickingOverdue by rememberSaveable { mutableStateOf(false) }
    var editing by remember { mutableStateOf<QuietPeriod?>(null) }
    var deleting by remember { mutableStateOf<QuietPeriod?>(null) }
    val spacing = AppTheme.spacing

    Column(
        modifier.widthIn(max = LayoutWidths.contentMax).padding(top = spacing.sectionGap),
        verticalArrangement = Arrangement.spacedBy(spacing.cardGap),
    ) {
        Text(
            stringResource(Res.string.settings_reminders),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        DefaultRemindersCard(
            preferences,
            viewModel,
            onPickDefault = { pickingDefault = true },
            onPickOverdue = { pickingOverdue = true },
        )

        Text(
            stringResource(Res.string.auto_title),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        AutoRemindersCard(viewModel)

        Text(
            stringResource(Res.string.settings_quiet),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        QuietHoursCard(periods, viewModel, onEdit = { editing = it })
        SystemRestrictionsCard()
    }

    NotificationDialogs(
        defaultTime = timeOfDay(preferences.defaultMinute).takeIf { pickingDefault },
        overdueTime = timeOfDay(preferences.overdueMinute ?: preferences.defaultMinute).takeIf { pickingOverdue },
        onDismissDefault = { pickingDefault = false },
        onDismissOverdue = { pickingOverdue = false },
        onDefaultPicked = {
            viewModel.setDefaultMinute(it.minuteOfDay())
            pickingDefault = false
        },
        onOverduePicked = {
            viewModel.setOverdueMinute(it.minuteOfDay())
            pickingOverdue = false
        },
    )
    editing?.let { period ->
        QuietPeriodDialog(
            initial = period,
            onDismiss = { editing = null },
            onSave = { viewModel.save(it) { editing = null } },
            onDelete =
                if (period.id.isBlank()) {
                    null
                } else {
                    {
                        deleting = period
                        editing = null
                    }
                },
        )
    }
    deleting?.let { period ->
        ConfirmDelete(Res.string.quiet_delete_title, Res.string.quiet_delete_text, { deleting = null }) {
            viewModel.delete(period)
            deleting = null
        }
    }
}

/** The time pickers of the default reminders; each one is open while its time is not null. */
@Composable
private fun NotificationDialogs(
    defaultTime: LocalTime?,
    overdueTime: LocalTime?,
    onDismissDefault: () -> Unit,
    onDismissOverdue: () -> Unit,
    onDefaultPicked: (LocalTime) -> Unit,
    onOverduePicked: (LocalTime) -> Unit,
) {
    if (defaultTime != null) {
        TimePickDialog(
            title = stringResource(Res.string.settings_default_time),
            initial = defaultTime,
            onDismiss = onDismissDefault,
            onConfirm = onDefaultPicked,
        )
    }
    if (overdueTime != null) {
        TimePickDialog(
            title = stringResource(Res.string.settings_overdue),
            initial = overdueTime,
            onDismiss = onDismissOverdue,
            onConfirm = onOverduePicked,
        )
    }
}
