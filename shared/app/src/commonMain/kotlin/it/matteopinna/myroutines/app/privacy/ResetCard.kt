package it.matteopinna.myroutines.app.privacy

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import it.matteopinna.myroutines.app.resources.Res
import it.matteopinna.myroutines.app.resources.reset_backup_failed
import it.matteopinna.myroutines.app.resources.reset_cloud
import it.matteopinna.myroutines.app.resources.reset_cloud_failed
import it.matteopinna.myroutines.app.resources.reset_device
import it.matteopinna.myroutines.app.resources.reset_done
import it.matteopinna.myroutines.app.resources.reset_hint
import it.matteopinna.myroutines.app.resources.reset_running
import it.matteopinna.myroutines.app.resources.reset_start
import it.matteopinna.myroutines.app.resources.reset_title
import it.matteopinna.myroutines.designsystem.component.Button
import it.matteopinna.myroutines.designsystem.component.DangerZone
import it.matteopinna.myroutines.designsystem.component.SectionHeader
import it.matteopinna.myroutines.sync.reset.ResetResult
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@Composable
internal fun ResetCard() {
    val viewModel = koinViewModel<ResetViewModel>()
    val state by viewModel.state.collectAsStateWithLifecycle()
    val sync by viewModel.sync.collectAsStateWithLifecycle()
    var cloudChosen by rememberSaveable { mutableStateOf(false) }
    var device by rememberSaveable { mutableStateOf(false) }
    var confirming by rememberSaveable { mutableStateOf(false) }
    val cloud = cloudChosen && sync.account != null

    SectionHeader(stringResource(Res.string.reset_title))
    DangerZone {
        Text(stringResource(Res.string.reset_hint), style = MaterialTheme.typography.bodySmall)
        Choice(stringResource(Res.string.reset_cloud), cloud, enabled = sync.account != null) { cloudChosen = it }
        Choice(stringResource(Res.string.reset_device), device, enabled = true) { device = it }
        Button(onClick = { confirming = true }, enabled = (cloud || device) && !state.running) {
            Text(stringResource(if (state.running) Res.string.reset_running else Res.string.reset_start))
        }
        state.result?.let { ResultText(it) }
    }
    if (confirming) {
        ResetConfirmation(cloud, device, onDismiss = { confirming = false }) {
            confirming = false
            viewModel.run(cloud, device)
        }
    }
}

@Composable
private fun Choice(label: String, checked: Boolean, enabled: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().toggleable(checked, enabled = enabled, role = Role.Checkbox, onValueChange = onChange),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Checkbox(checked = checked, onCheckedChange = null, enabled = enabled)
        Text(label, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun ResultText(result: ResetResult) {
    val text =
        when (result) {
            ResetResult.DONE -> Res.string.reset_done
            ResetResult.BACKUP_FAILED -> Res.string.reset_backup_failed
            ResetResult.CLOUD_FAILED -> Res.string.reset_cloud_failed
        }
    Text(stringResource(text), style = MaterialTheme.typography.bodyMedium)
}
