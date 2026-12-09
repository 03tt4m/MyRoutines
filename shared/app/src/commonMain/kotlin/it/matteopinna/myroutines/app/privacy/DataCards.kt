package it.matteopinna.myroutines.app.privacy

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import it.matteopinna.myroutines.app.lock.LocalDeviceAuthenticator
import it.matteopinna.myroutines.app.resources.Res
import it.matteopinna.myroutines.app.resources.privacy_actions_title
import it.matteopinna.myroutines.app.resources.privacy_content_title
import it.matteopinna.myroutines.app.resources.privacy_local_text
import it.matteopinna.myroutines.app.resources.privacy_local_title
import it.matteopinna.myroutines.app.resources.privacy_open_backup
import it.matteopinna.myroutines.app.resources.privacy_open_diagnostics
import it.matteopinna.myroutines.app.resources.privacy_open_lock
import it.matteopinna.myroutines.app.resources.privacy_open_trash
import it.matteopinna.myroutines.app.resources.privacy_permissions
import it.matteopinna.myroutines.app.resources.privacy_remove_text
import it.matteopinna.myroutines.app.resources.privacy_remove_title
import it.matteopinna.myroutines.app.resources.privacy_retention_text
import it.matteopinna.myroutines.app.resources.privacy_retention_title
import it.matteopinna.myroutines.app.settings.backup.TableLabels
import it.matteopinna.myroutines.database.export.CsvExporter
import it.matteopinna.myroutines.database.export.ExportableTable
import it.matteopinna.myroutines.database.trash.Trash
import it.matteopinna.myroutines.designsystem.component.OutlinedButton
import it.matteopinna.myroutines.designsystem.component.SectionCard
import it.matteopinna.myroutines.designsystem.component.SectionHeader
import it.matteopinna.myroutines.designsystem.settings.SettingsSection
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject

@Composable
internal fun LocalDataCard() {
    SectionHeader(stringResource(Res.string.privacy_local_title))
    SectionCard { Text(stringResource(Res.string.privacy_local_text), style = MaterialTheme.typography.bodyMedium) }
}

/** How many items of each kind are stored; empty kinds are left out. */
@Composable
internal fun StoredContentCard() {
    val exporter = koinInject<CsvExporter>()
    val tables by produceState(emptyList<ExportableTable>()) { value = exporter.available() }
    SectionHeader(stringResource(Res.string.privacy_content_title))
    SectionCard {
        tables.filter { it.rows > 0 }.forEach { table ->
            Row(Modifier.fillMaxWidth()) {
                Text(TableLabels.of(table.name), Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                Text(table.rows.toString(), style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

@Composable
internal fun ActionsCard() {
    val open = LocalOpenSettings.current
    val permissions = LocalSystemPermissions.current
    val destinations =
        listOfNotNull(
            Res.string.privacy_open_backup to SettingsSection.BACKUP,
            Res.string.privacy_open_trash to SettingsSection.TRASH,
            (Res.string.privacy_open_lock to SettingsSection.SECURITY)
                .takeIf { LocalDeviceAuthenticator.current != null },
            Res.string.privacy_open_diagnostics to SettingsSection.DIAGNOSTICS,
        )
    SectionHeader(stringResource(Res.string.privacy_actions_title))
    SectionCard {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
            destinations.forEach { (label, section) ->
                OutlinedButton(onClick = { open(section) }) { Text(stringResource(label)) }
            }
            if (permissions != null) {
                OutlinedButton(onClick = permissions) { Text(stringResource(Res.string.privacy_permissions)) }
            }
        }
    }
}

@Composable
internal fun RetentionCard() {
    SectionHeader(stringResource(Res.string.privacy_retention_title))
    SectionCard {
        Text(
            stringResource(Res.string.privacy_retention_text, Trash.RETENTION_DAYS),
            style = MaterialTheme.typography.bodyMedium,
        )
    }
    SectionHeader(stringResource(Res.string.privacy_remove_title))
    SectionCard { Text(stringResource(Res.string.privacy_remove_text), style = MaterialTheme.typography.bodyMedium) }
}
