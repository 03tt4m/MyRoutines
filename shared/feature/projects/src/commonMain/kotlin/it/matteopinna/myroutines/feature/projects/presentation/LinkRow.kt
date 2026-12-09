package it.matteopinna.myroutines.feature.projects.presentation

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Done
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import it.matteopinna.myroutines.designsystem.component.TextButton
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.projects.domain.ProjectLink
import it.matteopinna.myroutines.feature.projects.resources.Res
import it.matteopinna.myroutines.feature.projects.resources.cancel
import it.matteopinna.myroutines.feature.projects.resources.docs_add_link
import it.matteopinna.myroutines.feature.projects.resources.docs_checklist
import it.matteopinna.myroutines.feature.projects.resources.docs_checklist_deleted
import it.matteopinna.myroutines.feature.projects.resources.docs_drive
import it.matteopinna.myroutines.feature.projects.resources.docs_edit
import it.matteopinna.myroutines.feature.projects.resources.docs_link_title
import it.matteopinna.myroutines.feature.projects.resources.docs_link_url
import it.matteopinna.myroutines.feature.projects.resources.docs_link_url_hint
import it.matteopinna.myroutines.feature.projects.resources.docs_open
import it.matteopinna.myroutines.feature.projects.resources.docs_open_checklist
import it.matteopinna.myroutines.feature.projects.resources.docs_open_routines
import it.matteopinna.myroutines.feature.projects.resources.docs_remove
import it.matteopinna.myroutines.feature.projects.resources.docs_routine
import it.matteopinna.myroutines.feature.projects.resources.docs_routine_deleted
import it.matteopinna.myroutines.feature.projects.resources.save
import it.matteopinna.myroutines.feature.tasks.domain.ProjectLinkKind
import it.matteopinna.myroutines.feature.tasks.presentation.editor.EditorCard
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun LinkRow(
    link: ProjectLink,
    onOpen: () -> Unit,
    onEdit: () -> Unit,
    onRemove: () -> Unit,
    canEdit: Boolean = true,
) {
    val routine = link.kind == ProjectLinkKind.ROUTINE
    val checklist = link.kind == ProjectLinkKind.CHECKLIST
    val inApp = routine || checklist
    val icon =
        when {
            checklist -> Icons.Rounded.Done
            routine -> Icons.Rounded.Refresh
            link.isDrive -> ProjectIcons.Folder
            else -> ProjectIcons.Link
        }
    val subtitle =
        when {
            checklist && link.targetTitle == null -> stringResource(Res.string.docs_checklist_deleted)
            checklist -> stringResource(Res.string.docs_checklist)
            routine && link.targetTitle == null -> stringResource(Res.string.docs_routine_deleted)
            routine -> stringResource(Res.string.docs_routine)
            link.isDrive -> stringResource(Res.string.docs_drive)
            else -> link.url.orEmpty()
        }
    EditorCard {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.group),
        ) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Column(Modifier.weight(1f).heightIn(min = 48.dp).clickable(role = Role.Button, onClick = onOpen)) {
                Text(
                    if (inApp) link.targetTitle ?: link.title else link.title,
                    style = MaterialTheme.typography.bodyLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            IconButton(onClick = onOpen) {
                Icon(
                    Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription =
                        stringResource(
                            when {
                                routine -> Res.string.docs_open_routines
                                checklist -> Res.string.docs_open_checklist
                                else -> Res.string.docs_open
                            },
                        ),
                )
            }
            if (!inApp && canEdit) {
                IconButton(
                    onClick = onEdit,
                ) { Icon(Icons.Rounded.Edit, contentDescription = stringResource(Res.string.docs_edit)) }
            }
            if (canEdit) {
                IconButton(onClick = onRemove) {
                    Icon(Icons.Rounded.Close, contentDescription = stringResource(Res.string.docs_remove))
                }
            }
        }
    }
}

/** Title and address of a link; [address] null edits only the title. */
@Composable
internal fun LinkDialog(
    title: String,
    address: String?,
    onDismiss: () -> Unit,
    onConfirm: (title: String, address: String) -> Unit,
) {
    var titleText by remember { mutableStateOf(title) }
    var addressText by remember { mutableStateOf(address.orEmpty()) }
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(ProjectIcons.Link, contentDescription = null) },
        title = { Text(stringResource(if (title.isEmpty()) Res.string.docs_add_link else Res.string.docs_edit)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.group)) {
                if (address != null) {
                    OutlinedTextField(
                        value = addressText,
                        onValueChange = { addressText = it },
                        label = { Text(stringResource(Res.string.docs_link_url)) },
                        placeholder = { Text(stringResource(Res.string.docs_link_url_hint)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                OutlinedTextField(
                    value = titleText,
                    onValueChange = { titleText = it },
                    label = { Text(stringResource(Res.string.docs_link_title)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onConfirm(titleText, addressText) },
                enabled = if (address != null) addressText.isNotBlank() else titleText.isNotBlank(),
            ) { Text(stringResource(Res.string.save)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(Res.string.cancel)) } },
    )
}
