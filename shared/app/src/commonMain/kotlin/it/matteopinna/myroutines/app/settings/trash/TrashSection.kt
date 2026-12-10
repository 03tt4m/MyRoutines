package it.matteopinna.myroutines.app.settings.trash

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import it.matteopinna.myroutines.app.resources.Res
import it.matteopinna.myroutines.app.resources.cancel
import it.matteopinna.myroutines.app.resources.trash_confirm_all_text
import it.matteopinna.myroutines.app.resources.trash_confirm_all_title
import it.matteopinna.myroutines.app.resources.trash_confirm_one_text
import it.matteopinna.myroutines.app.resources.trash_confirm_one_title
import it.matteopinna.myroutines.app.resources.trash_delete
import it.matteopinna.myroutines.app.resources.trash_deleted_on
import it.matteopinna.myroutines.app.resources.trash_empty
import it.matteopinna.myroutines.app.resources.trash_empty_all
import it.matteopinna.myroutines.app.resources.trash_hint
import it.matteopinna.myroutines.app.resources.trash_kind_commitment
import it.matteopinna.myroutines.app.resources.trash_kind_event
import it.matteopinna.myroutines.app.resources.trash_kind_goal
import it.matteopinna.myroutines.app.resources.trash_kind_inbox
import it.matteopinna.myroutines.app.resources.trash_kind_project
import it.matteopinna.myroutines.app.resources.trash_kind_routine
import it.matteopinna.myroutines.app.resources.trash_kind_task
import it.matteopinna.myroutines.app.resources.trash_restore
import it.matteopinna.myroutines.app.resources.trash_title
import it.matteopinna.myroutines.core.time.ZoneProvider
import it.matteopinna.myroutines.core.time.shortDateLabel
import it.matteopinna.myroutines.core.time.today
import it.matteopinna.myroutines.database.trash.Trash
import it.matteopinna.myroutines.database.trash.TrashItem
import it.matteopinna.myroutines.database.trash.TrashKind
import it.matteopinna.myroutines.designsystem.component.DangerZone
import it.matteopinna.myroutines.designsystem.component.OutlinedButton
import it.matteopinna.myroutines.designsystem.component.SettingsHeading
import it.matteopinna.myroutines.designsystem.component.ShowMessages
import it.matteopinna.myroutines.designsystem.component.TextButton
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import kotlinx.datetime.toLocalDateTime
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import kotlin.time.Clock
import kotlin.time.Instant

/** Settings > Trash (ADR 0014): what was deleted, to bring back or to delete for good. */
@Composable
internal fun TrashSection(modifier: Modifier = Modifier) {
    val viewModel = koinViewModel<TrashViewModel>()
    val items by viewModel.items.collectAsStateWithLifecycle()
    ShowMessages(viewModel.messages)
    var confirmOne by remember { mutableStateOf<TrashItem?>(null) }
    var confirmAll by remember { mutableStateOf(false) }
    val spacing = AppTheme.spacing

    Column(modifier, verticalArrangement = Arrangement.spacedBy(spacing.cardGap)) {
        SettingsHeading(stringResource(Res.string.trash_title))
        Text(
            stringResource(Res.string.trash_hint, Trash.RETENTION_DAYS),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        val current = items ?: return@Column
        if (current.isEmpty()) {
            Text(stringResource(Res.string.trash_empty), style = MaterialTheme.typography.bodyMedium)
            return@Column
        }
        current.forEach { item ->
            TrashRow(item, onRestore = { viewModel.restore(item) }, onDelete = { confirmOne = item })
        }
        DangerZone {
            OutlinedButton(onClick = { confirmAll = true }) { Text(stringResource(Res.string.trash_empty_all)) }
        }
    }

    confirmOne?.let { item ->
        ConfirmDialog(
            title = stringResource(Res.string.trash_confirm_one_title),
            text = stringResource(Res.string.trash_confirm_one_text, item.title),
            onConfirm = {
                viewModel.purge(item)
                confirmOne = null
            },
            onDismiss = { confirmOne = null },
        )
    }
    if (confirmAll) {
        ConfirmDialog(
            title = stringResource(Res.string.trash_confirm_all_title),
            text = stringResource(Res.string.trash_confirm_all_text, items.orEmpty().size),
            onConfirm = {
                viewModel.purgeAll()
                confirmAll = false
            },
            onDismiss = { confirmAll = false },
        )
    }
}

@Composable
private fun TrashRow(item: TrashItem, onRestore: () -> Unit, onDelete: () -> Unit) {
    val spacing = AppTheme.spacing
    val zone = koinInject<ZoneProvider>().current()
    val today = koinInject<Clock>().today(zone)
    val deletedOn = Instant.fromEpochMilliseconds(item.deletedAt).toLocalDateTime(zone).date
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .clip(MaterialTheme.shapes.medium)
                .background(MaterialTheme.colorScheme.surfaceContainerLow)
                .padding(spacing.cardPadding),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(item.title, style = MaterialTheme.typography.bodyLarge, maxLines = 2)
            Text(
                stringResource(
                    Res.string.trash_deleted_on,
                    stringResource(item.kind.label()),
                    shortDateLabel(deletedOn, today),
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        IconButton(onClick = onRestore) {
            Icon(Icons.Rounded.Refresh, contentDescription = stringResource(Res.string.trash_restore))
        }
        IconButton(onClick = onDelete) {
            Icon(Icons.Rounded.Delete, contentDescription = stringResource(Res.string.trash_delete))
        }
    }
}

@Composable
private fun ConfirmDialog(title: String, text: String, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { Text(text) },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(stringResource(Res.string.trash_delete), color = MaterialTheme.colorScheme.error)
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(Res.string.cancel)) } },
    )
}

private fun TrashKind.label(): StringResource =
    when (this) {
        TrashKind.TASK -> Res.string.trash_kind_task
        TrashKind.PROJECT -> Res.string.trash_kind_project
        TrashKind.EVENT -> Res.string.trash_kind_event
        TrashKind.ROUTINE -> Res.string.trash_kind_routine
        TrashKind.GOAL -> Res.string.trash_kind_goal
        TrashKind.INBOX -> Res.string.trash_kind_inbox
        TrashKind.COMMITMENT -> Res.string.trash_kind_commitment
    }
