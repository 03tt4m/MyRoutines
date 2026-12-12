package it.matteopinna.myroutines.sync.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import it.matteopinna.myroutines.designsystem.component.Hint
import it.matteopinna.myroutines.designsystem.component.LayoutWidths
import it.matteopinna.myroutines.designsystem.component.SectionCard
import it.matteopinna.myroutines.designsystem.component.ShowMessages
import it.matteopinna.myroutines.designsystem.component.TextButton
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.sync.resources.Res
import it.matteopinna.myroutines.sync.resources.calendar_disconnect
import it.matteopinna.myroutines.sync.resources.sync_cancel
import it.matteopinna.myroutines.sync.resources.tasks_clashes
import it.matteopinna.myroutines.sync.resources.tasks_disconnect_text
import it.matteopinna.myroutines.sync.resources.tasks_disconnect_title
import it.matteopinna.myroutines.sync.resources.tasks_lists
import it.matteopinna.myroutines.sync.resources.tasks_lists_empty
import it.matteopinna.myroutines.sync.resources.tasks_lists_hint
import it.matteopinna.myroutines.sync.resources.tasks_waiting
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

/** Settings, "Google Tasks" (ADR 0016): connection, lists, imports to accept and values set aside. */
@Composable
internal fun TasksSection(modifier: Modifier = Modifier) {
    val viewModel = koinViewModel<TasksAccountViewModel>()
    val copyViewModel = koinViewModel<GoogleCopyViewModel>()
    val copyState by copyViewModel.state.collectAsStateWithLifecycle()
    val status by viewModel.status.collectAsStateWithLifecycle()
    val device by viewModel.device.collectAsStateWithLifecycle()
    val lists by viewModel.lists.collectAsStateWithLifecycle()
    val targets by viewModel.targets.collectAsStateWithLifecycle()
    val waiting by viewModel.waiting.collectAsStateWithLifecycle()
    val clashes by viewModel.clashes.collectAsStateWithLifecycle()
    val confirm by viewModel.confirmImports.collectAsStateWithLifecycle()
    val connecting by viewModel.connecting.collectAsStateWithLifecycle()
    val consent = rememberTasksConsent()
    ShowMessages(viewModel.messages.messages)
    var confirmDisconnect by rememberSaveable { mutableStateOf(false) }
    val spacing = AppTheme.spacing

    Column(
        modifier.widthIn(max = LayoutWidths.contentMax).padding(top = spacing.sectionGap),
        verticalArrangement = Arrangement.spacedBy(spacing.cardGap),
    ) {
        TasksAccountCard(
            status,
            device,
            viewModel.automaticWriters,
            connecting,
            viewModel,
            { viewModel.connect(consent) },
        ) {
            confirmDisconnect = true
        }
        // The lists are shown wherever this account is connected: the choices are shared.
        if (status.connected) {
            Title(stringResource(Res.string.tasks_lists))
            SectionCard {
                Hint(stringResource(if (lists.isEmpty()) Res.string.tasks_lists_empty else Res.string.tasks_lists_hint))
                lists.forEach { list -> TasksListRow(list, targets, viewModel::save) }
                TasksImportChoice(confirm, viewModel::setConfirmImports)
            }
            CopyDevicesSection(copyState, copyViewModel, showTimeout = false, tasksOnly = true)
        }
        if (waiting.isNotEmpty()) {
            Title(stringResource(Res.string.tasks_waiting))
            SectionCard { waiting.forEach { task -> TasksWaitingItem(task, viewModel) } }
        }
        if (clashes.isNotEmpty()) {
            Title(stringResource(Res.string.tasks_clashes))
            SectionCard { clashes.forEach { clash -> TasksClashItem(clash, viewModel) } }
        }
    }

    if (confirmDisconnect) {
        DisconnectTasksDialog(onDismiss = { confirmDisconnect = false }) {
            confirmDisconnect = false
            viewModel.disconnect()
        }
    }
}

@Composable
private fun DisconnectTasksDialog(onDismiss: () -> Unit, onConfirm: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.tasks_disconnect_title)) },
        text = { Text(stringResource(Res.string.tasks_disconnect_text)) },
        confirmButton = { TextButton(onClick = onConfirm) { Text(stringResource(Res.string.calendar_disconnect)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(Res.string.sync_cancel)) } },
    )
}
