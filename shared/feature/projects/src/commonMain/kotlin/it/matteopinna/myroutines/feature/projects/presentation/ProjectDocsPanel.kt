package it.matteopinna.myroutines.feature.projects.presentation

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import it.matteopinna.myroutines.designsystem.component.EmptyState
import it.matteopinna.myroutines.designsystem.component.SectionHeader
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.projects.domain.LinkedGoal
import it.matteopinna.myroutines.feature.projects.domain.ProjectLink
import it.matteopinna.myroutines.feature.projects.domain.RoutineChoice
import it.matteopinna.myroutines.feature.tasks.domain.ProjectLinkKind
import it.matteopinna.myroutines.feature.tasks.presentation.editor.EditorCard
import it.matteopinna.myroutines.feature.projects.resources.Res
import it.matteopinna.myroutines.feature.projects.resources.cancel
import it.matteopinna.myroutines.feature.projects.resources.docs_add_link
import it.matteopinna.myroutines.feature.projects.resources.docs_add_routine
import it.matteopinna.myroutines.feature.projects.resources.docs_drive
import it.matteopinna.myroutines.feature.projects.resources.docs_edit
import it.matteopinna.myroutines.feature.projects.resources.docs_empty
import it.matteopinna.myroutines.feature.projects.resources.docs_goals
import it.matteopinna.myroutines.feature.projects.resources.docs_goals_empty
import it.matteopinna.myroutines.feature.projects.resources.docs_link_title
import it.matteopinna.myroutines.feature.projects.resources.docs_link_url
import it.matteopinna.myroutines.feature.projects.resources.docs_link_url_hint
import it.matteopinna.myroutines.feature.projects.resources.docs_links
import it.matteopinna.myroutines.feature.projects.resources.docs_open
import it.matteopinna.myroutines.feature.projects.resources.docs_open_goals
import it.matteopinna.myroutines.feature.projects.resources.docs_open_routines
import it.matteopinna.myroutines.feature.projects.resources.docs_remove
import it.matteopinna.myroutines.feature.projects.resources.docs_routine
import it.matteopinna.myroutines.feature.projects.resources.docs_routine_deleted
import it.matteopinna.myroutines.feature.projects.resources.docs_routines_empty
import it.matteopinna.myroutines.feature.projects.resources.save
import org.jetbrains.compose.resources.stringResource

/** Callbacks of the documents view; the two link ones return false when the address is not valid. */
internal class DocsActions(
    val onAddLink: (title: String, address: String) -> Boolean,
    val onUpdateLink: (ProjectLink, title: String, address: String?) -> Boolean,
    val onLinkRoutine: (RoutineChoice) -> Unit,
    val onRemove: (ProjectLink) -> Unit,
    val onOpenFailed: () -> Unit,
    val onOpenRoutines: () -> Unit,
    val onOpenGoals: () -> Unit,
)

/** Pages, Drive files and folders, routines, and the goals that count the project (spec §3 Notes/files). */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ProjectDocsPanel(
    links: List<ProjectLink>,
    routines: List<RoutineChoice>,
    goals: List<LinkedGoal>,
    actions: DocsActions,
) {
    var adding by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<ProjectLink?>(null) }
    var pickingRoutine by remember { mutableStateOf(false) }
    val uriHandler = LocalUriHandler.current
    val open = { url: String -> runCatching { uriHandler.openUri(url) }.onFailure { actions.onOpenFailed() } }

    SectionHeader(stringResource(Res.string.docs_links))
    FlowRow(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
        OutlinedButton(onClick = { adding = true }) {
            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(ButtonDefaults.IconSize))
            Text(stringResource(Res.string.docs_add_link), Modifier.padding(start = ButtonDefaults.IconSpacing))
        }
        Box {
            val linked = links.mapNotNullTo(mutableSetOf()) { it.targetId }
            val available = routines.filterNot { it.id in linked }
            OutlinedButton(onClick = { pickingRoutine = true }) {
                Icon(
                    Icons.Rounded.Refresh,
                    contentDescription = null,
                    modifier = Modifier.size(ButtonDefaults.IconSize),
                )
                Text(stringResource(Res.string.docs_add_routine), Modifier.padding(start = ButtonDefaults.IconSpacing))
            }
            DropdownMenu(expanded = pickingRoutine, onDismissRequest = { pickingRoutine = false }) {
                if (available.isEmpty()) {
                    DropdownMenuItem(
                        text = { Text(stringResource(Res.string.docs_routines_empty)) },
                        enabled = false,
                        onClick = {},
                    )
                }
                available.forEach { routine ->
                    DropdownMenuItem(text = { Text(routine.title) }, onClick = {
                        pickingRoutine = false
                        actions.onLinkRoutine(routine)
                    })
                }
            }
        }
    }
    val documentLinks = links.filter { it.kind != ProjectLinkKind.CALENDAR_EVENT }
    if (documentLinks.isEmpty()) EmptyState(stringResource(Res.string.docs_empty))
    documentLinks.forEach { link ->
        LinkRow(
            link = link,
            onOpen = {
                when (link.kind) {
                    ProjectLinkKind.URL -> link.url?.let(open)
                    ProjectLinkKind.ROUTINE -> actions.onOpenRoutines()
                    ProjectLinkKind.CALENDAR_EVENT -> Unit
                }
            },
            onEdit = { editing = link },
            onRemove = { actions.onRemove(link) },
        )
    }

    SectionHeader(stringResource(Res.string.docs_goals))
    if (goals.isEmpty()) {
        Text(
            stringResource(Res.string.docs_goals_empty),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    goals.forEach { goal ->
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.group),
        ) {
            Icon(ProjectIcons.Flag, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Text(goal.title, style = MaterialTheme.typography.bodyLarge)
        }
    }
    TextButton(onClick = actions.onOpenGoals) { Text(stringResource(Res.string.docs_open_goals)) }

    if (adding) {
        LinkDialog(title = "", address = "", onDismiss = { adding = false }) { title, address ->
            if (actions.onAddLink(title, address)) adding = false
        }
    }
    editing?.let { link ->
        LinkDialog(
            title = link.title,
            address = if (link.kind == ProjectLinkKind.URL) link.url.orEmpty() else null,
            onDismiss = { editing = null },
        ) { title, address ->
            if (actions.onUpdateLink(link, title, address)) editing = null
        }
    }
}

@Composable
private fun LinkRow(link: ProjectLink, onOpen: () -> Unit, onEdit: () -> Unit, onRemove: () -> Unit) {
    val routine = link.kind == ProjectLinkKind.ROUTINE
    val icon =
        when {
            routine -> Icons.Rounded.Refresh
            link.isDrive -> ProjectIcons.Folder
            else -> ProjectIcons.Link
        }
    val subtitle =
        when {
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
            Column(Modifier.weight(1f).clickable(onClick = onOpen)) {
                Text(
                    if (routine) link.targetTitle ?: link.title else link.title,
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
                            if (routine) Res.string.docs_open_routines else Res.string.docs_open,
                        ),
                )
            }
            if (!routine) {
                IconButton(
                    onClick = onEdit,
                ) { Icon(Icons.Rounded.Edit, contentDescription = stringResource(Res.string.docs_edit)) }
            }
            IconButton(onClick = onRemove) {
                Icon(Icons.Rounded.Close, contentDescription = stringResource(Res.string.docs_remove))
            }
        }
    }
}

/** Title and address of a link; [address] null edits only the title. */
@Composable
private fun LinkDialog(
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
