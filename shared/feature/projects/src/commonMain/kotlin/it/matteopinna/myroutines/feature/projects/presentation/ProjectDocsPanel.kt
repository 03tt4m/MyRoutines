package it.matteopinna.myroutines.feature.projects.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Done
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import it.matteopinna.myroutines.designsystem.component.EmptyState
import it.matteopinna.myroutines.designsystem.component.OutlinedButton
import it.matteopinna.myroutines.designsystem.component.SectionHeader
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.projects.domain.ChecklistChoice
import it.matteopinna.myroutines.feature.projects.domain.ProjectLink
import it.matteopinna.myroutines.feature.projects.domain.RoutineChoice
import it.matteopinna.myroutines.feature.projects.resources.Res
import it.matteopinna.myroutines.feature.projects.resources.docs_add_checklist
import it.matteopinna.myroutines.feature.projects.resources.docs_add_link
import it.matteopinna.myroutines.feature.projects.resources.docs_add_routine
import it.matteopinna.myroutines.feature.projects.resources.docs_checklists_empty
import it.matteopinna.myroutines.feature.projects.resources.docs_empty
import it.matteopinna.myroutines.feature.projects.resources.docs_links
import it.matteopinna.myroutines.feature.projects.resources.docs_routines_empty
import it.matteopinna.myroutines.feature.tasks.domain.ProjectLinkKind
import org.jetbrains.compose.resources.stringResource

/** Pages, Drive files and folders, routines and checklists of the project (spec §3 Notes/files). */
@Composable
internal fun ProjectDocsPanel(
    links: List<ProjectLink>,
    routines: List<RoutineChoice>,
    checklists: List<ChecklistChoice>,
    actions: DocsActions,
    canEdit: Boolean = true,
) {
    var adding by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<ProjectLink?>(null) }
    val uriHandler = LocalUriHandler.current
    val open = { url: String -> runCatching { uriHandler.openUri(url) }.onFailure { actions.onOpenFailed() } }

    SectionHeader(stringResource(Res.string.docs_links))
    if (canEdit) {
        AddLinkButtons(links, routines, checklists, actions, onAddLink = { adding = true })
        AttachFileButton(actions.uploading, actions.onAttachFile)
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
                    ProjectLinkKind.CHECKLIST -> link.targetId?.let(actions.onOpenChecklist)
                    ProjectLinkKind.CALENDAR_EVENT -> Unit
                }
            },
            onEdit = { editing = link },
            onRemove = { actions.onRemove(link) },
            canEdit = canEdit,
        )
    }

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

/** Adds an address, or links one of the routines and checklists not linked yet. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AddLinkButtons(
    links: List<ProjectLink>,
    routines: List<RoutineChoice>,
    checklists: List<ChecklistChoice>,
    actions: DocsActions,
    onAddLink: () -> Unit,
) {
    val linked = links.mapNotNullTo(mutableSetOf()) { it.targetId }
    FlowRow(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
        OutlinedButton(onClick = onAddLink) {
            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(ButtonDefaults.IconSize))
            Text(stringResource(Res.string.docs_add_link), Modifier.padding(start = ButtonDefaults.IconSpacing))
        }
        LinkPicker(
            label = stringResource(Res.string.docs_add_routine),
            icon = Icons.Rounded.Refresh,
            empty = stringResource(Res.string.docs_routines_empty),
            choices = routines.filterNot { it.id in linked },
            title = { it.title },
            onPick = actions.onLinkRoutine,
        )
        LinkPicker(
            label = stringResource(Res.string.docs_add_checklist),
            icon = Icons.Rounded.Done,
            empty = stringResource(Res.string.docs_checklists_empty),
            choices = checklists.filterNot { it.id in linked },
            title = { it.title },
            onPick = actions.onLinkChecklist,
        )
    }
}
