package it.matteopinna.myroutines.feature.tasks.presentation.inbox

import androidx.compose.foundation.background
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
import it.matteopinna.myroutines.feature.tasks.presentation.common.CaptureField
import it.matteopinna.myroutines.feature.tasks.resources.Res
import it.matteopinna.myroutines.feature.tasks.resources.capture_button
import it.matteopinna.myroutines.feature.tasks.resources.capture_placeholder
import it.matteopinna.myroutines.feature.tasks.resources.inbox_convert
import it.matteopinna.myroutines.feature.tasks.resources.inbox_delete
import it.matteopinna.myroutines.feature.tasks.resources.inbox_type_task
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun InboxScreen(
    title: String,
    emptyText: String,
    onOpenTask: (String) -> Unit,
    onConvert: (InboxDraft) -> Unit,
    modifier: Modifier = Modifier,
) {
    val viewModel = koinViewModel<InboxViewModel>()
    val items by viewModel.items.collectAsStateWithLifecycle()
    val suggestions by viewModel.suggestions.collectAsStateWithLifecycle()
    ShowMessages(viewModel.messages)
    val spacing = AppTheme.spacing

    // Two collectors: a collect never returns, so each flow needs its own effect.
    LaunchedEffect(viewModel) { viewModel.openTaskEvents.collect(onOpenTask) }
    LaunchedEffect(viewModel) { viewModel.conversionEvents.collect(onConvert) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = spacing.pageHorizontal, end = spacing.pageHorizontal, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(spacing.denseRowGap),
    ) {
        item(key = "header") {
            Column {
                PageHeader(title = title)
                CaptureField(
                    placeholder = stringResource(Res.string.capture_placeholder),
                    actionLabel = stringResource(Res.string.capture_button),
                    onSubmit = viewModel::capture,
                    modifier = Modifier.fillMaxWidth().widthIn(max = LayoutWidths.contentMax),
                )
                Spacer(Modifier.height(spacing.cardGap))
            }
        }
        val current = items
        when {
            current == null -> {
                Unit
            }

            current.isEmpty() -> {
                item(key = "empty") { EmptyState(emptyText) }
            }

            else -> {
                items(current, key = { it.id }) { item ->
                    InboxRow(
                        item = item,
                        suggestion = suggestions[item.id],
                        onConvertToTask = { viewModel.convertToTask(item) },
                        onConvert = { type -> viewModel.convertTo(item, type) },
                        onApply = { viewModel.apply(item, it) },
                        onDelete = { viewModel.delete(item) },
                        modifier = itemMotion().widthIn(max = LayoutWidths.contentMax),
                    )
                }
            }
        }
    }
}

@Composable
private fun InboxRow(
    item: InboxItem,
    suggestion: InboxSuggestion?,
    onConvertToTask: () -> Unit,
    onConvert: (ConversionType) -> Unit,
    onApply: (InboxHint) -> Unit,
    onDelete: () -> Unit,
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
                modifier = Modifier.weight(1f).padding(vertical = 8.dp),
            )
            ConvertMenu(onConvertToTask, onConvert)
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
private fun ConvertMenu(onConvertToTask: () -> Unit, onConvert: (ConversionType) -> Unit) {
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
