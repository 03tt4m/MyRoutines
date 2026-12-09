package it.matteopinna.myroutines.app.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.LifecycleResumeEffect
import it.matteopinna.myroutines.app.platform.DevicePermission
import it.matteopinna.myroutines.app.platform.DevicePermissions
import it.matteopinna.myroutines.app.resources.Res
import it.matteopinna.myroutines.app.resources.permission_alarms
import it.matteopinna.myroutines.app.resources.permission_alarms_text
import it.matteopinna.myroutines.app.resources.permission_battery
import it.matteopinna.myroutines.app.resources.permission_battery_text
import it.matteopinna.myroutines.app.resources.permission_granted
import it.matteopinna.myroutines.app.resources.permission_missing
import it.matteopinna.myroutines.app.resources.permission_notifications
import it.matteopinna.myroutines.app.resources.permission_notifications_text
import it.matteopinna.myroutines.app.resources.permission_open
import it.matteopinna.myroutines.app.resources.settings_group_permissions
import it.matteopinna.myroutines.app.resources.settings_permissions
import it.matteopinna.myroutines.app.resources.settings_permissions_keywords
import it.matteopinna.myroutines.designsystem.component.OutlinedButton
import it.matteopinna.myroutines.designsystem.settings.SettingsHeader
import it.matteopinna.myroutines.designsystem.settings.SettingsItem
import it.matteopinna.myroutines.designsystem.settings.SettingsPage
import it.matteopinna.myroutines.designsystem.settings.SettingsSection
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import org.jetbrains.compose.resources.stringResource

/** Without [permissions] (on Windows) the page has no items, so the hub does not show it. */
internal class PermissionsSettingsPage(
    private val permissions: DevicePermissions?,
) : SettingsPage {
    override val section = SettingsSection.PERMISSIONS

    @Composable
    override fun header() =
        SettingsHeader(
            stringResource(Res.string.settings_permissions),
            stringResource(Res.string.settings_group_permissions),
        )

    @Composable
    override fun items(): List<SettingsItem> =
        if (permissions == null) {
            emptyList()
        } else {
            listOf(
                SettingsItem(
                    "permissions",
                    stringResource(Res.string.settings_permissions),
                    stringResource(Res.string.settings_permissions_keywords),
                ),
            )
        }

    @Composable
    override fun Content(visibleIds: Set<String>) {
        if (permissions == null) return
        // Read again when the user comes back from the system settings.
        var reads by remember { mutableIntStateOf(0) }
        LifecycleResumeEffect(Unit) {
            reads++
            onPauseOrDispose {}
        }
        Column(verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.cardGap)) {
            DevicePermission.entries.forEach { permission ->
                val granted = remember(reads, permission) { permissions.isGranted(permission) }
                PermissionRow(permission, granted) { permissions.open(permission) }
            }
        }
    }
}

@Composable
private fun PermissionRow(permission: DevicePermission, granted: Boolean, onOpen: () -> Unit) {
    val (title, text) =
        when (permission) {
            DevicePermission.NOTIFICATIONS -> {
                Res.string.permission_notifications to Res.string.permission_notifications_text
            }

            DevicePermission.EXACT_ALARMS -> {
                Res.string.permission_alarms to Res.string.permission_alarms_text
            }

            DevicePermission.BATTERY -> {
                Res.string.permission_battery to Res.string.permission_battery_text
            }
        }
    Column(verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.denseRowGap)) {
        Text(stringResource(title), style = MaterialTheme.typography.titleSmall)
        Text(
            stringResource(text),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            stringResource(if (granted) Res.string.permission_granted else Res.string.permission_missing),
            style = MaterialTheme.typography.labelLarge,
            color = if (granted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
        )
        OutlinedButton(onClick = onOpen) { Text(stringResource(Res.string.permission_open)) }
    }
}
