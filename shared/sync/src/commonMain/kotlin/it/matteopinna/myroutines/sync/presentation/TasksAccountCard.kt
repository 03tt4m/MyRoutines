package it.matteopinna.myroutines.sync.presentation

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import it.matteopinna.myroutines.designsystem.component.Button
import it.matteopinna.myroutines.designsystem.component.Hint
import it.matteopinna.myroutines.designsystem.component.OutlinedButton
import it.matteopinna.myroutines.designsystem.component.SectionCard
import it.matteopinna.myroutines.sync.engine.SyncProblem
import it.matteopinna.myroutines.sync.resources.Res
import it.matteopinna.myroutines.sync.resources.calendar_not_configured
import it.matteopinna.myroutines.sync.resources.sync_last
import it.matteopinna.myroutines.sync.resources.sync_never
import it.matteopinna.myroutines.sync.resources.sync_problem_local
import it.matteopinna.myroutines.sync.resources.sync_problem_offline
import it.matteopinna.myroutines.sync.resources.sync_problem_server
import it.matteopinna.myroutines.sync.resources.sync_running
import it.matteopinna.myroutines.sync.resources.tasks_connect
import it.matteopinna.myroutines.sync.resources.tasks_connected
import it.matteopinna.myroutines.sync.resources.tasks_expired
import it.matteopinna.myroutines.sync.resources.tasks_hint
import it.matteopinna.myroutines.sync.resources.tasks_no_device
import it.matteopinna.myroutines.sync.resources.tasks_other_device
import it.matteopinna.myroutines.sync.resources.tasks_report
import it.matteopinna.myroutines.sync.resources.tasks_take_over
import it.matteopinna.myroutines.sync.resources.tasks_this_device
import it.matteopinna.myroutines.sync.resources.tasks_writer_hint
import it.matteopinna.myroutines.sync.tasks.TasksStatus
import org.jetbrains.compose.resources.stringResource

/** The connection to Google Tasks on this device, its state and which device does the syncing. */
@Composable
internal fun TasksAccountCard(
    status: TasksStatus,
    device: TasksDevice,
    automaticWriters: Boolean,
    connecting: Boolean,
    viewModel: TasksAccountViewModel,
    onConnect: () -> Unit,
    onDisconnect: () -> Unit,
) {
    SectionCard {
        when {
            !status.available -> {
                Hint(stringResource(Res.string.calendar_not_configured))
            }

            !status.connected -> {
                Hint(stringResource(Res.string.tasks_hint))
                ConnectButton(connecting, onConnect)
            }

            else -> {
                Text(stringResource(Res.string.tasks_connected), style = MaterialTheme.typography.bodyLarge)
                TasksStatusLines(status)
                if (automaticWriters) {
                    Hint(stringResource(Res.string.tasks_writer_hint))
                } else {
                    DeviceChoice(device, viewModel::takeOver)
                }
                if (status.problem == SyncProblem.SIGNED_OUT) ConnectButton(connecting, onConnect)
                Actions(running = status.running, onRefresh = viewModel::refresh, onDisconnect = onDisconnect)
            }
        }
    }
}

@Composable
private fun DeviceChoice(device: TasksDevice, onTakeOver: () -> Unit) {
    if (device.thisOne) {
        Hint(stringResource(Res.string.tasks_this_device))
        return
    }
    val other = device.otherName
    Hint(
        if (other ==
            null
        ) {
            stringResource(Res.string.tasks_no_device)
        } else {
            stringResource(Res.string.tasks_other_device, other)
        },
    )
    OutlinedButton(onClick = onTakeOver) { Text(stringResource(Res.string.tasks_take_over)) }
}

@Composable
private fun ConnectButton(connecting: Boolean, onConnect: () -> Unit) {
    Button(onClick = onConnect, enabled = !connecting) {
        Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text(stringResource(Res.string.tasks_connect))
    }
}

@Composable
private fun TasksStatusLines(status: TasksStatus) {
    val last = status.lastSuccessAt
    Hint(
        when {
            status.running -> stringResource(Res.string.sync_running)
            last == null -> stringResource(Res.string.sync_never)
            else -> stringResource(Res.string.sync_last, dateTime(last))
        },
    )
    status.lastReport?.takeIf { it.active }?.let { Hint(stringResource(Res.string.tasks_report, it.sent, it.received)) }
    when (status.problem) {
        SyncProblem.OFFLINE -> Problem(stringResource(Res.string.sync_problem_offline))

        SyncProblem.SIGNED_OUT -> Problem(stringResource(Res.string.tasks_expired))

        SyncProblem.SERVER, SyncProblem.QUOTA -> Problem(stringResource(Res.string.sync_problem_server))

        SyncProblem.LOCAL -> Problem(stringResource(Res.string.sync_problem_local))

        // Only the cloud sync can be reset.
        SyncProblem.CLOUD_RESET, null -> Unit
    }
}
