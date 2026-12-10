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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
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
import it.matteopinna.myroutines.feature.tasks.domain.Note
import it.matteopinna.myroutines.feature.tasks.domain.NoteKind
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
    val notesModel = koinViewModel<NotesViewModel>()
    val notes by notesModel.items.collectAsStateWithLifecycle()
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var filter by rememberSaveable { mutableStateOf<NoteKind?>(null) }
    var editing by remember { mutableStateOf<Note?>(null) }
    var editingInbox by remember { mutableStateOf<InboxItem?>(null) }
    ShowMessages(viewModel.messages)
    ShowMessages(notesModel.messages)
    CollectEvents(viewModel, onOpenTask, onConvert)
    val spacing = AppTheme.spacing

    // Editing an entry or a note takes the whole page; the list returns on Salva or Annulla.
    if (editingInbox == null && editing == null) {
        LazyColumn(
            modifier = modifier.fillMaxSize(),
            contentPadding =
                PaddingValues(start = spacing.pageHorizontal, end = spacing.pageHorizontal, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(spacing.denseRowGap),
        ) {
            item(key = "header") {
                Column {
                    PageHeader(title = title)
                    CaptureField(
                        placeholder = stringResource(Res.string.capture_placeholder),
                        actionLabel = stringResource(Res.string.capture_button),
                        onSubmit = viewModel::capture,
                        modifier = Modifier.widthIn(max = LayoutWidths.contentMax).fillMaxWidth(),
                    )
                    Spacer(Modifier.height(spacing.cardGap))
                    InboxTabs(tab) { tab = it }
                    Spacer(Modifier.height(spacing.cardGap))
                }
            }
            if (tab == 1) {
                notesItems(notes, filter, { filter = it }, { editing = it }, notesModel)
            } else {
                val current = items
                when {
                    current == null -> {
                        Unit
                    }

                    current.isEmpty() -> {
                        item(key = "empty") { InboxEmpty(emptyText) }
                    }

                    else -> {
                        items(current, key = { it.id }) { item ->
                            InboxRow(
                                item = item,
                                suggestion = suggestions[item.id],
                                onConvertToTask = { viewModel.convertToTask(item) },
                                onConvert = { type -> viewModel.convertTo(item, type) },
                                onKeep = { kind -> viewModel.convertToNote(item, kind) },
                                onApply = { viewModel.apply(item, it) },
                                onDelete = { viewModel.delete(item) },
                                onEdit = { editingInbox = item },
                                modifier = itemMotion().widthIn(max = LayoutWidths.contentMax),
                            )
                        }
                    }
                }
            }
        }
    }
    InboxDialogs(
        editingInbox,
        editing,
        onSaveInbox = {
            editingInbox?.let { item -> viewModel.edit(item, it) }
            editingInbox = null
        },
        onSaveNote = {
            notesModel.save(it)
            editing = null
        },
        onDismissInbox = { editingInbox = null },
        onDismissNote = { editing = null },
    )
}

/** Centred under the capture field, not across the whole window. */
@Composable
private fun InboxEmpty(text: String) {
    Box(Modifier.widthIn(max = LayoutWidths.contentMax).fillMaxWidth()) { EmptyState(text) }
}

@Composable
private fun InboxDialogs(
    inbox: InboxItem?,
    note: Note?,
    onSaveInbox: (String) -> Unit,
    onSaveNote: (Note) -> Unit,
    onDismissInbox: () -> Unit,
    onDismissNote: () -> Unit,
) {
    inbox?.let { InboxEditPage(it, onSaveInbox, onDismissInbox) }
    note?.let { NoteEditorPage(it, onSaveNote, onDismissNote) }
}

/** Two collectors: a collect never returns, so each flow needs its own effect. */
@Composable
private fun CollectEvents(viewModel: InboxViewModel, onOpenTask: (String) -> Unit, onConvert: (InboxDraft) -> Unit) {
    LaunchedEffect(viewModel) { viewModel.openTaskEvents.collect(onOpenTask) }
    LaunchedEffect(viewModel) { viewModel.conversionEvents.collect(onConvert) }
}
