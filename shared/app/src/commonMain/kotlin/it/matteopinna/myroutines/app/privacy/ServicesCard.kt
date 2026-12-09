package it.matteopinna.myroutines.app.privacy

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import it.matteopinna.myroutines.app.resources.Res
import it.matteopinna.myroutines.app.resources.privacy_connected
import it.matteopinna.myroutines.app.resources.privacy_connected_as
import it.matteopinna.myroutines.app.resources.privacy_drive
import it.matteopinna.myroutines.app.resources.privacy_manage
import it.matteopinna.myroutines.app.resources.privacy_not_connected
import it.matteopinna.myroutines.app.resources.privacy_services_title
import it.matteopinna.myroutines.app.resources.privacy_sync
import it.matteopinna.myroutines.designsystem.component.SectionCard
import it.matteopinna.myroutines.designsystem.component.SectionHeader
import it.matteopinna.myroutines.designsystem.component.TextButton
import it.matteopinna.myroutines.designsystem.settings.SettingsSection
import it.matteopinna.myroutines.sync.calendar.CalendarCoordinator
import it.matteopinna.myroutines.sync.drive.DriveBackups
import it.matteopinna.myroutines.sync.engine.SyncCoordinator
import it.matteopinna.myroutines.sync.tasks.TasksCoordinator
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject

@Composable
internal fun ServicesCard() {
    val sync by koinInject<SyncCoordinator>().status.collectAsStateWithLifecycle()
    val calendar by koinInject<CalendarCoordinator>().status.collectAsStateWithLifecycle()
    val tasks by koinInject<TasksCoordinator>().status.collectAsStateWithLifecycle()
    val drive = koinInject<DriveBackups>()
    val driveState by remember { drive.observe() }.collectAsStateWithLifecycle(null)

    SectionHeader(stringResource(Res.string.privacy_services_title))
    SectionCard {
        ServiceRow(stringResource(Res.string.privacy_sync), accountText(sync.account?.email), SettingsSection.SYNC)
        ServiceRow("Google Calendar", accountText(calendar.email), SettingsSection.CALENDAR)
        ServiceRow("Google Tasks", connectedText(tasks.connected), SettingsSection.GOOGLE_TASKS)
        ServiceRow(
            stringResource(Res.string.privacy_drive),
            connectedText(driveState?.connected == true),
            SettingsSection.BACKUP,
        )
    }
}

@Composable
private fun accountText(email: String?): String =
    if (email == null) {
        stringResource(Res.string.privacy_not_connected)
    } else {
        stringResource(Res.string.privacy_connected_as, email)
    }

@Composable
private fun connectedText(connected: Boolean): String =
    stringResource(if (connected) Res.string.privacy_connected else Res.string.privacy_not_connected)

@Composable
private fun ServiceRow(name: String, status: String, section: SettingsSection) {
    val open = LocalOpenSettings.current
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(name, style = MaterialTheme.typography.bodyLarge)
            Text(status, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        TextButton(onClick = { open(section) }) { Text(stringResource(Res.string.privacy_manage)) }
    }
}
