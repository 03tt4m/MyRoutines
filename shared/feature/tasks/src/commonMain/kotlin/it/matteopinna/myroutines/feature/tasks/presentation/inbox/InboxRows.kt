package it.matteopinna.myroutines.feature.tasks.presentation.inbox

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material3.AssistChip
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import it.matteopinna.myroutines.core.inbox.ConversionType
import it.matteopinna.myroutines.core.inbox.InboxDraft
import it.matteopinna.myroutines.designsystem.component.EmptyState
import it.matteopinna.myroutines.designsystem.component.LayoutWidths
import it.matteopinna.myroutines.designsystem.component.PageHeader
import it.matteopinna.myroutines.designsystem.component.ShowMessages
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.designsystem.theme.itemMotion
import it.matteopinna.myroutines.feature.tasks.domain.InboxHint
import it.matteopinna.myroutines.feature.tasks.domain.InboxItem
import it.matteopinna.myroutines.feature.tasks.domain.NoteKind
import it.matteopinna.myroutines.feature.tasks.presentation.common.CaptureField
import it.matteopinna.myroutines.feature.tasks.resources.Res
import it.matteopinna.myroutines.feature.tasks.resources.capture_button
import it.matteopinna.myroutines.feature.tasks.resources.capture_placeholder
import it.matteopinna.myroutines.feature.tasks.resources.inbox_convert
import it.matteopinna.myroutines.feature.tasks.resources.inbox_delete
import it.matteopinna.myroutines.feature.tasks.resources.inbox_keep_as
import it.matteopinna.myroutines.feature.tasks.resources.inbox_type_task
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@Composable
internal fun InboxRow(
    item: InboxItem,
    suggestion: InboxSuggestion?,
    onConvertToTask: () -> Unit,
    onConvert: (ConversionType) -> Unit,
    onKeep: (NoteKind) -> Unit,
    onApply: (InboxHint) -> Unit,
    onDelete: () -> Unit,
    onEdit: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .padding(start = 16.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                item.rawText,
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.weight(1f).clickable(role = Role.Button, onClick = onEdit).padding(vertical = 8.dp),
            )
            ConvertMenu(onConvertToTask, onConvert, onKeep)
            IconButton(onClick = onDelete) {
                Icon(Icons.Rounded.Delete, contentDescription = stringResource(Res.string.inbox_delete))
            }
        }
        if (suggestion != null) {
            AssistChip(onClick = { onApply(suggestion.hint) }, label = { Text(suggestion.label()) })
        }
    }
}

/** "Trasforma in": a task right away, the other types through their editor. */
@Composable
private fun ConvertMenu(onConvertToTask: () -> Unit, onConvert: (ConversionType) -> Unit, onKeep: (NoteKind) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { open = true }) {
            Icon(
                Icons.AutoMirrored.Rounded.ArrowForward,
                contentDescription = stringResource(Res.string.inbox_convert),
                tint = MaterialTheme.colorScheme.primary,
            )
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            Text(
                stringResource(Res.string.inbox_convert),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
            )
            ConvertItem(Res.string.inbox_type_task, Icons.Rounded.CheckCircle) {
                open = false
                onConvertToTask()
            }
            ConversionType.entries.forEach { type ->
                ConvertItem(type.label(), type.icon()) {
                    open = false
                    onConvert(type)
                }
            }
            Text(
                stringResource(Res.string.inbox_keep_as),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
            )
            NoteKind.entries.forEach { kind ->
                ConvertItem(kind.label(), kind.icon()) {
                    open = false
                    onKeep(kind)
                }
            }
        }
    }
}

@Composable
private fun ConvertItem(label: StringResource, icon: ImageVector, onClick: () -> Unit) {
    DropdownMenuItem(
        text = { Text(stringResource(label)) },
        leadingIcon = { Icon(icon, contentDescription = null) },
        onClick = onClick,
    )
}
