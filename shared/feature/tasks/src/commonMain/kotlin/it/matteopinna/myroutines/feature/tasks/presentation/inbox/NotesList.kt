package it.matteopinna.myroutines.feature.tasks.presentation.inbox

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.MailOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import it.matteopinna.myroutines.designsystem.component.EmptyState
import it.matteopinna.myroutines.designsystem.component.FilterChip
import it.matteopinna.myroutines.designsystem.component.LayoutWidths
import it.matteopinna.myroutines.designsystem.component.TextButton
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.tasks.domain.Note
import it.matteopinna.myroutines.feature.tasks.domain.NoteKind
import it.matteopinna.myroutines.feature.tasks.resources.Res
import it.matteopinna.myroutines.feature.tasks.resources.inbox_delete
import it.matteopinna.myroutines.feature.tasks.resources.notes_all
import it.matteopinna.myroutines.feature.tasks.resources.notes_empty
import it.matteopinna.myroutines.feature.tasks.resources.notes_new
import it.matteopinna.myroutines.feature.tasks.resources.notes_open
import it.matteopinna.myroutines.feature.tasks.resources.notes_to_inbox
import it.matteopinna.myroutines.feature.tasks.resources.notes_to_task
import org.jetbrains.compose.resources.stringResource

private const val BODY_LINES = 3

/** The kept notes, filtered by kind: a filter row, then one card per note. */
@OptIn(ExperimentalLayoutApi::class)
internal fun LazyListScope.notesItems(
    notes: List<Note>?,
    filter: NoteKind?,
    onFilter: (NoteKind?) -> Unit,
    onOpen: (Note) -> Unit,
    model: NotesViewModel,
) {
    item(key = "notes-new") {
        TextButton(onClick = { onOpen(model.newNote()) }) { Text(stringResource(Res.string.notes_new)) }
    }
    item(key = "notes-filter") {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
            FilterChip(selected = filter == null, onClick = {
                onFilter(null)
            }, label = { Text(stringResource(Res.string.notes_all)) })
            NoteKind.entries.forEach { kind ->
                FilterChip(
                    shape = MaterialTheme.shapes.small,
                    selected = filter == kind,
                    onClick = { onFilter(kind) },
                    label = { Text(stringResource(kind.label())) },
                )
            }
        }
    }
    val shown = notes?.filter { filter == null || it.kind == filter }
    if (shown != null &&
        shown.isEmpty()
    ) {
        item(key = "notes-empty") { EmptyState(stringResource(Res.string.notes_empty)) }
    }
    items(shown.orEmpty(), key = { it.id }) { note ->
        NoteCard(note, { onOpen(note) }, { model.delete(note) }, { model.backToInbox(note) }, { model.toTask(note) })
    }
}

@Composable
private fun NoteCard(
    note: Note,
    onOpen: () -> Unit,
    onDelete: () -> Unit,
    onToInbox: () -> Unit,
    onToTask: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val links = LocalUriHandler.current
    Column(
        Modifier
            .widthIn(max = LayoutWidths.contentMax)
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .background(colors.surfaceContainerLow)
            .heightIn(min = 48.dp)
            .clickable(role = Role.Button, onClick = onOpen)
            .padding(start = 16.dp, end = 4.dp, top = 8.dp, bottom = 4.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(note.kind.icon(), contentDescription = stringResource(note.kind.label()), tint = colors.primary)
            Text(
                note.title,
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.weight(1f).padding(start = 12.dp),
            )
            IconButton(onClick = onToInbox) {
                Icon(Icons.Rounded.MailOutline, contentDescription = stringResource(Res.string.notes_to_inbox))
            }
            IconButton(onClick = onToTask) {
                Icon(Icons.Rounded.CheckCircle, contentDescription = stringResource(Res.string.notes_to_task))
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Rounded.Delete, contentDescription = stringResource(Res.string.inbox_delete))
            }
        }
        if (note.body.isNotBlank()) {
            Text(
                note.body,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onSurfaceVariant,
                maxLines = BODY_LINES,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (note.url.isNotBlank()) {
            TextButton(onClick = { runCatching { links.openUri(note.url) } }) {
                Text(
                    stringResource(Res.string.notes_open) + " " + note.url,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
