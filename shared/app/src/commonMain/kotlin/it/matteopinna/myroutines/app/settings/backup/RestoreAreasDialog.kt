package it.matteopinna.myroutines.app.settings.backup

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import it.matteopinna.myroutines.app.resources.Res
import it.matteopinna.myroutines.app.resources.backup_recover_confirm
import it.matteopinna.myroutines.app.resources.backup_recover_hint
import it.matteopinna.myroutines.app.resources.backup_recover_title
import it.matteopinna.myroutines.app.resources.cancel
import it.matteopinna.myroutines.app.resources.restore_area_calendar
import it.matteopinna.myroutines.app.resources.restore_area_checklists
import it.matteopinna.myroutines.app.resources.restore_area_goals
import it.matteopinna.myroutines.app.resources.restore_area_inbox
import it.matteopinna.myroutines.app.resources.restore_area_places
import it.matteopinna.myroutines.app.resources.restore_area_projects
import it.matteopinna.myroutines.app.resources.restore_area_reminders
import it.matteopinna.myroutines.app.resources.restore_area_routines
import it.matteopinna.myroutines.app.resources.restore_area_settings
import it.matteopinna.myroutines.app.resources.restore_area_tasks
import it.matteopinna.myroutines.app.resources.restore_area_templates
import it.matteopinna.myroutines.app.resources.restore_area_time
import it.matteopinna.myroutines.database.backup.BackupPreview
import it.matteopinna.myroutines.database.backup.RestoreArea
import it.matteopinna.myroutines.designsystem.component.TextButton
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/** Chooses which parts of a backup to bring back; only the parts it contains are offered. */
@Composable
internal fun RestoreAreasDialog(
    preview: BackupPreview,
    onDismiss: () -> Unit,
    onRecover: (Set<RestoreArea>) -> Unit,
) {
    var chosen by remember { mutableStateOf(emptySet<RestoreArea>()) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.backup_recover_title)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Text(stringResource(Res.string.backup_recover_hint), style = MaterialTheme.typography.bodySmall)
                RestoreArea.entries.filter { it.rowsIn(preview) > 0 }.forEach { area ->
                    AreaRow(area, checked = area in chosen) { on ->
                        chosen = if (on) chosen + area else chosen - area
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onRecover(chosen) }, enabled = chosen.isNotEmpty()) {
                Text(stringResource(Res.string.backup_recover_confirm))
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(Res.string.cancel)) } },
    )
}

@Composable
private fun AreaRow(area: RestoreArea, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().toggleable(checked, role = Role.Checkbox, onValueChange = onChange),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Checkbox(checked = checked, onCheckedChange = null)
        Text(stringResource(area.label), style = MaterialTheme.typography.bodyMedium)
    }
}

private val RestoreArea.label: StringResource
    get() =
        when (this) {
            RestoreArea.TASKS -> Res.string.restore_area_tasks
            RestoreArea.PROJECTS -> Res.string.restore_area_projects
            RestoreArea.CALENDAR -> Res.string.restore_area_calendar
            RestoreArea.ROUTINES -> Res.string.restore_area_routines
            RestoreArea.GOALS -> Res.string.restore_area_goals
            RestoreArea.TIME -> Res.string.restore_area_time
            RestoreArea.INBOX -> Res.string.restore_area_inbox
            RestoreArea.CHECKLISTS -> Res.string.restore_area_checklists
            RestoreArea.PLACES -> Res.string.restore_area_places
            RestoreArea.REMINDERS -> Res.string.restore_area_reminders
            RestoreArea.TEMPLATES -> Res.string.restore_area_templates
            RestoreArea.SETTINGS -> Res.string.restore_area_settings
        }
