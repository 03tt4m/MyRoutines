package it.matteopinna.myroutines.feature.tasks.presentation.inbox

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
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
import it.matteopinna.myroutines.feature.tasks.domain.InboxItem
import it.matteopinna.myroutines.feature.tasks.presentation.common.CaptureField
import it.matteopinna.myroutines.feature.tasks.resources.Res
import it.matteopinna.myroutines.feature.tasks.resources.capture_button
import it.matteopinna.myroutines.feature.tasks.resources.capture_placeholder
import it.matteopinna.myroutines.feature.tasks.resources.inbox_delete
import it.matteopinna.myroutines.feature.tasks.resources.inbox_to_task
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
    ShowMessages(viewModel.messages)
    val spacing = AppTheme.spacing

    // Open the newly created task in the Attività editor after conversion.
    LaunchedEffect(viewModel) {
        viewModel.openTaskEvents.collect { taskId ->
            onOpenTask(taskId)
        }
        viewModel.conversionEvents.collect { draft ->
            onConvert(draft)
        }
    }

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
                        onConvert = onConvert,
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
    onConvert: (InboxDraft) -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var menuOpen by remember { mutableStateOf(false) }

    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .clip(MaterialTheme.shapes.medium)
                .background(MaterialTheme.colorScheme.surfaceContainerLow)
                .padding(start = 16.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            item.rawText,
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.weight(1f).padding(vertical = 8.dp),
        )
        IconButton(onClick = { menuOpen = true }) {
            Icon(
                Icons.Filled.Add,
                contentDescription = stringResource(Res.string.inbox_to_task),
                tint = MaterialTheme.colorScheme.primary,
            )
        }
        IconButton(onClick = onDelete) {
            Icon(Icons.Rounded.Delete, contentDescription = stringResource(Res.string.inbox_delete))
        }

        DropdownMenu(
            expanded = menuOpen,
            onDismissRequest = { menuOpen = false },
        ) {
            ConversionType.values().forEach { type ->
                DropdownMenuItem(
                    onClick = {
                        menuOpen = false
                        onConvert(InboxDraft.of(item.id, type, item.rawText))
                    },
                    text = {
                        Text(text = type.name.lowercase().capitalize())
                    },
                )
            }
        }
    }
}
